package com.hrm.api.payroll.service;

import com.hrm.api.employees.dto.EmployeeDtos.EmployeeSummary;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.payroll.domain.EmployeeSalaryDetail;
import com.hrm.api.payroll.domain.PayrollEnums.ComponentCalculation;
import com.hrm.api.payroll.domain.PayrollEnums.PayDayBasis;
import com.hrm.api.payroll.domain.PayrollEnums.PayrollRunStatus;
import com.hrm.api.payroll.domain.PayrollEnums.SalaryComponentType;
import com.hrm.api.payroll.domain.PayrollSettings;
import com.hrm.api.payroll.domain.SalaryComponent;
import com.hrm.api.payroll.domain.SalaryStructure;
import com.hrm.api.payroll.dto.PayrollDtos.EmployeeSalaryDto;
import com.hrm.api.payroll.dto.PayrollDtos.PayrollSettingsDto;
import com.hrm.api.payroll.dto.PayrollDtos.SalaryComponentDto;
import com.hrm.api.payroll.dto.PayrollDtos.SalaryStructureDto;
import com.hrm.api.payroll.dto.PayrollDtos.SaveEmployeeSalaryRequest;
import com.hrm.api.payroll.dto.PayrollDtos.SaveSalaryComponentRequest;
import com.hrm.api.payroll.dto.PayrollDtos.SaveSalaryStructureRequest;
import com.hrm.api.payroll.dto.PayrollDtos.UpdatePayrollSettingsRequest;
import com.hrm.api.payroll.repository.EmployeeSalaryDetailRepository;
import com.hrm.api.payroll.repository.PayrollRunRepository;
import com.hrm.api.payroll.repository.PayrollSettingsRepository;
import com.hrm.api.payroll.repository.SalaryComponentRepository;
import com.hrm.api.payroll.repository.SalaryStructureRepository;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.tenancy.TenantContext;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Payroll set-up: company rules, salary structures with their components, and employee salaries. */
@Service
public class PayrollConfigurationService {

    static final Set<PayrollRunStatus> LOCKED = Set.of(PayrollRunStatus.Approved, PayrollRunStatus.Disbursed);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal MONTHS = BigDecimal.valueOf(12);

    private final PayrollSettingsRepository settingsRepository;
    private final SalaryStructureRepository structureRepository;
    private final SalaryComponentRepository componentRepository;
    private final EmployeeSalaryDetailRepository salaryRepository;
    private final PayrollRunRepository runRepository;
    private final EmployeeDirectory employees;
    private final AuditService auditService;
    private final HrmProperties.Provisioning.PayrollSeed seed;

    public PayrollConfigurationService(
        PayrollSettingsRepository settingsRepository,
        SalaryStructureRepository structureRepository,
        SalaryComponentRepository componentRepository,
        EmployeeSalaryDetailRepository salaryRepository,
        PayrollRunRepository runRepository,
        EmployeeDirectory employees,
        AuditService auditService,
        HrmProperties properties
    ) {
        this.settingsRepository = settingsRepository;
        this.structureRepository = structureRepository;
        this.componentRepository = componentRepository;
        this.salaryRepository = salaryRepository;
        this.runRepository = runRepository;
        this.employees = employees;
        this.auditService = auditService;
        this.seed = properties.provisioning().payroll();
    }

    // ---- Settings ----------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public PayrollSettingsDto getSettings() {
        UUID tenantId = TenantContext.requireTenantId();
        return toDto(settingsRepository.findByTenantId(tenantId).orElseGet(() -> defaults(tenantId)));
    }

    @Transactional
    public Result<PayrollSettingsDto> updateSettings(UpdatePayrollSettingsRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        PayrollSettings settings = settingsFor(tenantId);
        PayrollSettingsDto before = toDto(settings);
        settings.setCurrencyCode(req.currencyCode().toUpperCase(Locale.ROOT));
        settings.setPayDayBasis(req.payDayBasis());
        settings.setFixedDaysPerMonth(req.fixedDaysPerMonth());
        settings.setHalfDayLopFraction(req.halfDayLopFraction());
        settings.setExceptionDaysPayable(req.exceptionDaysPayable());
        settings.setUnrecordedDaysPayable(req.unrecordedDaysPayable());
        settingsRepository.save(settings);
        PayrollSettingsDto after = toDto(settings);
        auditService.record(tenantId, "PayrollSettings", settings.getId(), "Update", before, after);
        return Result.success(after);
    }

    /** The company's stored settings, saved from {@code hrm.provisioning.payroll} the first time a write needs them. */
    @Transactional
    PayrollSettings settingsFor(UUID tenantId) {
        return settingsRepository.findByTenantId(tenantId).orElseGet(() -> settingsRepository.save(defaults(tenantId)));
    }

    /** Read-only view of the company currency (the provisioning default until settings are saved). */
    @Transactional(readOnly = true)
    public String currencyCode(UUID tenantId) {
        return settingsRepository.findByTenantId(tenantId).map(PayrollSettings::getCurrencyCode)
            .orElseGet(() -> defaults(tenantId).getCurrencyCode());
    }

    private PayrollSettings defaults(UUID tenantId) {
        PayrollSettings s = new PayrollSettings();
        s.setTenantId(tenantId);
        s.setCurrencyCode(seed.currencyCode().toUpperCase(Locale.ROOT));
        s.setPayDayBasis(PayDayBasis.valueOf(seed.payDayBasis()));
        s.setFixedDaysPerMonth(seed.fixedDaysPerMonth());
        s.setHalfDayLopFraction(seed.halfDayLopFraction());
        s.setExceptionDaysPayable(seed.exceptionDaysPayable());
        s.setUnrecordedDaysPayable(seed.unrecordedDaysPayable());
        return s;
    }

    private static PayrollSettingsDto toDto(PayrollSettings s) {
        return new PayrollSettingsDto(s.getCurrencyCode(), s.getPayDayBasis(), s.getFixedDaysPerMonth(), s.getHalfDayLopFraction(),
            s.isExceptionDaysPayable(), s.isUnrecordedDaysPayable());
    }

    // ---- Salary structures -------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<SalaryStructureDto> getStructures() {
        UUID tenantId = TenantContext.requireTenantId();
        return toStructureDtos(tenantId, structureRepository.findAllByTenantIdOrderByNameAsc(tenantId));
    }

    @Transactional
    public Result<SalaryStructureDto> createStructure(SaveSalaryStructureRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        SalaryStructure structure = new SalaryStructure();
        structure.setTenantId(tenantId);
        return saveStructure(tenantId, structure, req, null);
    }

    @Transactional
    public Result<SalaryStructureDto> updateStructure(UUID id, SaveSalaryStructureRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        return Result.of(structureRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("PAY-001", "Salary structure not found."))
            .flatMap(structure -> saveStructure(tenantId, structure, req, toStructureDtos(tenantId, List.of(structure)).getFirst()));
    }

    private Result<SalaryStructureDto> saveStructure(UUID tenantId, SalaryStructure structure, SaveSalaryStructureRequest req, SalaryStructureDto before) {
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (structureRepository.existsByTenantIdAndCodeIgnoreCaseAndIdNot(tenantId, code, structure.getId())) {
            return Result.failure(DomainError.conflict("PAY-002", "A salary structure with code " + code + " already exists."));
        }
        Result<Void> components = validateComponents(req.components());
        if (components.isFailure()) {
            return components.propagateFailure();
        }
        structure.setCode(code);
        structure.setName(req.name().trim());
        structure.setDescription(req.description() == null ? "" : req.description().trim());
        structure.setActive(req.isActive());
        structureRepository.save(structure);
        componentRepository.deleteAllForStructure(tenantId, structure.getId());
        componentRepository.flush();
        int order = 0;
        for (SaveSalaryComponentRequest c : req.components()) {
            SalaryComponent component = new SalaryComponent();
            component.setTenantId(tenantId);
            component.setSalaryStructureId(structure.getId());
            component.setCode(c.code().trim().toUpperCase(Locale.ROOT));
            component.setName(c.name().trim());
            component.setComponentType(c.componentType());
            component.setCalculation(c.calculation());
            component.setCalculationValue(c.calculation() == ComponentCalculation.Remainder ? BigDecimal.ZERO : c.calculationValue());
            component.setBaseComponentCode(c.calculation() == ComponentCalculation.PercentOfComponent
                ? c.baseComponentCode().trim().toUpperCase(Locale.ROOT) : null);
            component.setProrated(c.calculation() != ComponentCalculation.PercentOfComponent && c.isProrated());
            component.setSortOrder(order++);
            componentRepository.save(component);
        }
        SalaryStructureDto after = toStructureDtos(tenantId, List.of(structure)).getFirst();
        auditService.record(tenantId, "SalaryStructure", structure.getId(), before == null ? "Create" : "Update", before, after);
        return Result.success(after);
    }

    /** Codes are unique, percentage bases refer to an earlier component, and at most one earning is the remainder. */
    static Result<Void> validateComponents(List<SaveSalaryComponentRequest> components) {
        Set<String> seen = new HashSet<>();
        boolean remainder = false;
        for (SaveSalaryComponentRequest c : components) {
            String code = c.code().trim().toUpperCase(Locale.ROOT);
            if (!seen.add(code)) {
                return Result.failure(DomainError.validation("PAY-003", "Component code " + code + " is used twice."));
            }
            boolean percent = c.calculation() == ComponentCalculation.PercentOfCtc || c.calculation() == ComponentCalculation.PercentOfComponent;
            if (percent && c.calculationValue().compareTo(HUNDRED) > 0) {
                return Result.failure(DomainError.validation("PAY-004", "Component " + code + " cannot exceed 100 percent."));
            }
            if (c.calculation() == ComponentCalculation.PercentOfComponent) {
                String base = c.baseComponentCode() == null ? "" : c.baseComponentCode().trim().toUpperCase(Locale.ROOT);
                if (base.isEmpty() || base.equals(code) || !seen.contains(base)) {
                    return Result.failure(DomainError.validation("PAY-005", "Component " + code + " must be based on an earlier component."));
                }
            }
            if (c.calculation() == ComponentCalculation.Remainder) {
                if (c.componentType() != SalaryComponentType.Earning || remainder) {
                    return Result.failure(DomainError.validation("PAY-006", "Only one earning can take the remainder of the CTC."));
                }
                remainder = true;
            }
        }
        return Result.ok();
    }

    List<SalaryStructureDto> toStructureDtos(UUID tenantId, Collection<SalaryStructure> structures) {
        Map<UUID, List<SalaryComponentDto>> components = structures.isEmpty() ? Map.of()
            : componentRepository.findAllByTenantIdAndSalaryStructureIdInOrderBySortOrderAsc(tenantId,
                    structures.stream().map(SalaryStructure::getId).toList()).stream()
                .collect(Collectors.groupingBy(SalaryComponent::getSalaryStructureId,
                    Collectors.mapping(PayrollConfigurationService::toComponentDto, Collectors.toList())));
        return structures.stream().map(s -> new SalaryStructureDto(s.getId(), s.getCode(), s.getName(), s.getDescription(), s.isActive(),
            components.getOrDefault(s.getId(), List.of()))).toList();
    }

    private static SalaryComponentDto toComponentDto(SalaryComponent c) {
        return new SalaryComponentDto(c.getId(), c.getCode(), c.getName(), c.getComponentType(), c.getCalculation(), c.getCalculationValue(),
            c.getBaseComponentCode(), c.isProrated(), c.getSortOrder());
    }

    // ---- Employee salaries -------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<EmployeeSalaryDto> getSalaries(UUID employeeId) {
        UUID tenantId = TenantContext.requireTenantId();
        List<EmployeeSalaryDetail> rows = employeeId == null
            ? salaryRepository.findAllByTenantIdOrderByEffectiveFromDesc(tenantId)
            : salaryRepository.findAllByTenantIdAndEmployeeIdOrderByEffectiveFromDesc(tenantId, employeeId);
        return toSalaryDtos(tenantId, rows);
    }

    @Transactional
    public Result<EmployeeSalaryDto> addSalary(SaveEmployeeSalaryRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        if (!employees.employeeExists(tenantId, req.employeeId())) {
            return Result.failure(DomainError.notFound("PAY-007", "Employee not found."));
        }
        SalaryStructure structure = structureRepository.findByIdAndTenantId(req.salaryStructureId(), tenantId).orElse(null);
        if (structure == null || !structure.isActive()) {
            return Result.failure(DomainError.notFound("PAY-008", "Active salary structure not found."));
        }
        if (salaryRepository.existsByTenantIdAndEmployeeIdAndEffectiveFrom(tenantId, req.employeeId(), req.effectiveFrom())) {
            return Result.failure(DomainError.conflict("PAY-009", "The employee already has a salary effective on this date."));
        }
        if (runRepository.existsByTenantIdAndStatusInAndPeriodEndGreaterThanEqual(tenantId, LOCKED, req.effectiveFrom())) {
            return Result.failure(DomainError.conflict("PAY-010", "An approved payroll already covers this date; choose a later effective date."));
        }
        EmployeeSalaryDetail salary = new EmployeeSalaryDetail();
        salary.setTenantId(tenantId);
        salary.setEmployeeId(req.employeeId());
        salary.setSalaryStructureId(structure.getId());
        salary.setAnnualCtc(req.annualCtc().setScale(2, RoundingMode.HALF_UP));
        salary.setEffectiveFrom(req.effectiveFrom());
        salary.setNotes(req.notes() == null ? "" : req.notes().trim());
        salaryRepository.save(salary);
        EmployeeSalaryDto dto = toSalaryDtos(tenantId, List.of(salary)).getFirst();
        auditService.record(tenantId, "EmployeeSalary", salary.getId(), "Create", null, dto);
        return Result.success(dto);
    }

    @Transactional
    public Result<Void> deleteSalary(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        EmployeeSalaryDetail salary = salaryRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (salary == null) {
            return Result.failure(DomainError.notFound("PAY-011", "Salary record not found."));
        }
        if (runRepository.existsByTenantIdAndStatusInAndPeriodEndGreaterThanEqual(tenantId, LOCKED, salary.getEffectiveFrom())) {
            return Result.failure(DomainError.conflict("PAY-012", "This salary was used by an approved payroll and is kept as history."));
        }
        EmployeeSalaryDto before = toSalaryDtos(tenantId, List.of(salary)).getFirst();
        salaryRepository.delete(salary);
        auditService.record(tenantId, "EmployeeSalary", id, "Delete", before, null);
        return Result.ok();
    }

    static BigDecimal monthly(BigDecimal annualCtc) {
        return annualCtc.divide(MONTHS, 2, RoundingMode.HALF_UP);
    }

    private List<EmployeeSalaryDto> toSalaryDtos(UUID tenantId, List<EmployeeSalaryDetail> rows) {
        Map<UUID, EmployeeSummary> people = employees.findAll(tenantId, rows.stream().map(EmployeeSalaryDetail::getEmployeeId).collect(Collectors.toSet()))
            .stream().collect(Collectors.toMap(EmployeeSummary::id, e -> e));
        Map<UUID, String> structures = structureRepository.findAllByTenantIdAndIdIn(tenantId,
                rows.stream().map(EmployeeSalaryDetail::getSalaryStructureId).collect(Collectors.toSet()))
            .stream().collect(Collectors.toMap(SalaryStructure::getId, SalaryStructure::getName));
        return rows.stream().map(r -> {
            EmployeeSummary e = people.get(r.getEmployeeId());
            return new EmployeeSalaryDto(r.getId(), r.getEmployeeId(), e == null ? "" : e.employeeCode(), e == null ? "" : e.fullName(),
                r.getSalaryStructureId(), structures.getOrDefault(r.getSalaryStructureId(), ""), r.getAnnualCtc(), monthly(r.getAnnualCtc()),
                r.getEffectiveFrom(), r.getNotes());
        }).toList();
    }
}
