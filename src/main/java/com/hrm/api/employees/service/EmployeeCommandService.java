package com.hrm.api.employees.service;

import com.hrm.api.employees.domain.Employee;
import com.hrm.api.employees.domain.EmployeeEmploymentDetail;
import com.hrm.api.employees.domain.EmployeeEnums;
import com.hrm.api.employees.domain.EmployeePersonalDetail;
import com.hrm.api.employees.domain.EmployeeReportingHistory;
import com.hrm.api.employees.domain.EmployeeStatusHistory;
import com.hrm.api.employees.dto.EmployeeDtos.CreateEmployeeRequest;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeDetailDto;
import com.hrm.api.employees.dto.EmployeeDtos.OffboardEmployeeRequest;
import com.hrm.api.employees.dto.EmployeeDtos.PersonalDetailInput;
import com.hrm.api.employees.dto.EmployeeDtos.TransferEmployeeRequest;
import com.hrm.api.employees.dto.EmployeeDtos.UpdateEmployeeRequest;
import com.hrm.api.employees.repository.EmployeeEmploymentDetailRepository;
import com.hrm.api.employees.repository.EmployeePersonalDetailRepository;
import com.hrm.api.employees.repository.EmployeeReportingHistoryRepository;
import com.hrm.api.employees.repository.EmployeeRepository;
import com.hrm.api.employees.repository.EmployeeStatusHistoryRepository;
import com.hrm.api.organization.service.OrganizationDirectory;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Employee master-data changes. Every reference (branch, department, designation, manager) is tenant-checked. */
@Service
public class EmployeeCommandService {

    private final EmployeeRepository employeeRepository;
    private final EmployeePersonalDetailRepository personalRepository;
    private final EmployeeEmploymentDetailRepository employmentRepository;
    private final EmployeeStatusHistoryRepository statusHistoryRepository;
    private final EmployeeReportingHistoryRepository reportingHistoryRepository;
    private final EmployeeDetailAssembler assembler;
    private final OrganizationDirectory organization;
    private final AuditService auditService;
    private final TenantClock clock;

    public EmployeeCommandService(
        EmployeeRepository employeeRepository,
        EmployeePersonalDetailRepository personalRepository,
        EmployeeEmploymentDetailRepository employmentRepository,
        EmployeeStatusHistoryRepository statusHistoryRepository,
        EmployeeReportingHistoryRepository reportingHistoryRepository,
        EmployeeDetailAssembler assembler,
        OrganizationDirectory organization,
        AuditService auditService,
        TenantClock clock
    ) {
        this.employeeRepository = employeeRepository;
        this.personalRepository = personalRepository;
        this.employmentRepository = employmentRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.reportingHistoryRepository = reportingHistoryRepository;
        this.assembler = assembler;
        this.organization = organization;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public Result<EmployeeDetailDto> createEmployee(CreateEmployeeRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        String code = req.employeeCode().trim().toUpperCase(Locale.ROOT);
        if (employeeRepository.existsByTenantIdAndEmployeeCode(tenantId, code)) {
            return Result.failure(DomainError.conflict("EMP-004", "Employee code '" + code + "' already exists."));
        }
        Result<Void> refs = validateReferences(tenantId, null, req.branchId(), req.departmentId(), req.designationId(), req.reportingManagerId());
        if (refs.isFailure()) {
            return refs.propagateFailure();
        }
        LocalDate today = clock.today(tenantId);

        Employee emp = new Employee();
        emp.setTenantId(tenantId);
        emp.setEmployeeCode(code);
        emp.setFullName(req.fullName().trim());
        emp.setWorkEmail(req.workEmail().trim().toLowerCase(Locale.ROOT));
        emp.setBiometricEmployeeCode(blankToNull(req.biometricEmployeeCode()));
        emp.setBranchId(req.branchId());
        emp.setDepartmentId(req.departmentId());
        emp.setDesignationId(req.designationId());
        emp.setReportingManagerId(req.reportingManagerId());
        emp.setAttendanceProcessingEnabled(req.attendanceProcessingEnabled());
        employeeRepository.save(emp);

        EmployeePersonalDetail personal = new EmployeePersonalDetail();
        personal.setTenantId(tenantId);
        personal.setEmployeeId(emp.getId());
        applyPersonalDetails(personal, req);
        personalRepository.save(personal);

        EmployeeEmploymentDetail employment = new EmployeeEmploymentDetail();
        employment.setTenantId(tenantId);
        employment.setEmployeeId(emp.getId());
        employment.setJoiningDate(req.joiningDate() != null ? req.joiningDate() : today);
        employment.setEmploymentType(req.employmentType() != null ? req.employmentType() : EmployeeEnums.EmploymentType.FullTime);
        employment.setEmploymentStatus(EmployeeEnums.EmploymentStatus.Active);
        employment.setProbationStatus(req.probationStatus() != null ? req.probationStatus() : EmployeeEnums.ProbationStatus.OnProbation);
        employment.setProbationEndDate(req.probationEndDate());
        employmentRepository.save(employment);

        recordStatusChange(tenantId, emp, EmployeeEnums.EmploymentStatus.Active, EmployeeEnums.EmploymentStatus.Active,
            emp.getBranchId(), emp.getDepartmentId(), employment.getJoiningDate(), "Initial onboarding");
        auditService.record(tenantId, "Employee", emp.getId(), "Create", null, Map.of("code", code, "name", emp.getFullName()));
        return Result.success(assembler.toDetail(tenantId, emp));
    }

    @Transactional
    public Result<EmployeeDetailDto> updateEmployee(UUID id, UpdateEmployeeRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Employee emp = employeeRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (emp == null) {
            return Result.failure(DomainError.notFound("EMP-002", "Employee not found."));
        }
        Map<String, Object> before = Map.of("name", emp.getFullName(), "email", emp.getWorkEmail());
        emp.setFullName(req.fullName().trim());
        emp.setWorkEmail(req.workEmail().trim().toLowerCase(Locale.ROOT));
        emp.setBiometricEmployeeCode(blankToNull(req.biometricEmployeeCode()));
        emp.setAttendanceProcessingEnabled(req.attendanceProcessingEnabled());

        EmployeePersonalDetail personal = personalRepository.findByEmployeeId(id).orElseGet(() -> {
            EmployeePersonalDetail fresh = new EmployeePersonalDetail();
            fresh.setTenantId(tenantId);
            fresh.setEmployeeId(id);
            return fresh;
        });
        applyPersonalDetails(personal, req);
        personal.setShowBirthdayToPeers(req.showBirthdayToPeers());
        personal.setShowAnniversaryToPeers(req.showAnniversaryToPeers());
        personalRepository.save(personal);

        employmentRepository.findByEmployeeId(id).ifPresent(detail -> {
            if (req.employmentType() != null) {
                detail.setEmploymentType(req.employmentType());
            }
            if (req.probationStatus() != null) {
                detail.setProbationStatus(req.probationStatus());
            }
            detail.setProbationEndDate(req.probationEndDate());
        });

        auditService.record(tenantId, "Employee", id, "Update", before, Map.of("name", emp.getFullName(), "email", emp.getWorkEmail()));
        return Result.success(assembler.toDetail(tenantId, emp));
    }

    @Transactional
    public Result<EmployeeDetailDto> transfer(UUID id, TransferEmployeeRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Employee emp = employeeRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (emp == null) {
            return Result.failure(DomainError.notFound("EMP-002", "Employee not found."));
        }
        UUID branchId = req.branchId() != null ? req.branchId() : emp.getBranchId();
        UUID departmentId = req.departmentId() != null ? req.departmentId() : emp.getDepartmentId();
        UUID designationId = req.designationId() != null ? req.designationId() : emp.getDesignationId();
        UUID managerId = req.reportingManagerId() != null ? req.reportingManagerId() : emp.getReportingManagerId();
        Result<Void> refs = validateReferences(tenantId, id, branchId, departmentId, designationId, managerId);
        if (refs.isFailure()) {
            return refs.propagateFailure();
        }

        UUID previousBranch = emp.getBranchId();
        UUID previousDepartment = emp.getDepartmentId();
        UUID previousManager = emp.getReportingManagerId();
        emp.setBranchId(branchId);
        emp.setDepartmentId(departmentId);
        emp.setDesignationId(designationId);
        emp.setReportingManagerId(managerId);

        EmployeeEnums.EmploymentStatus status = employmentRepository.findByEmployeeId(id)
            .map(EmployeeEmploymentDetail::getEmploymentStatus).orElse(EmployeeEnums.EmploymentStatus.Active);
        LocalDate effectiveFrom = req.effectiveFrom() != null ? req.effectiveFrom() : clock.today(tenantId);
        recordStatusChange(tenantId, emp, status, status, previousBranch, previousDepartment, effectiveFrom, trim(req.reason()));
        if (!Objects.equals(previousManager, managerId)) {
            EmployeeReportingHistory history = new EmployeeReportingHistory();
            history.setTenantId(tenantId);
            history.setEmployeeId(id);
            history.setPreviousManagerId(previousManager);
            history.setNewManagerId(managerId);
            history.setEffectiveFrom(effectiveFrom);
            history.setReason(trim(req.reason()));
            reportingHistoryRepository.save(history);
        }

        Map<String, Object> before = new HashMap<>();
        before.put("branch", previousBranch);
        before.put("department", previousDepartment);
        before.put("manager", previousManager);
        Map<String, Object> after = new HashMap<>();
        after.put("branch", branchId);
        after.put("department", departmentId);
        after.put("manager", managerId);
        auditService.record(tenantId, "Employee", id, "Transfer", before, after);
        return Result.success(assembler.toDetail(tenantId, emp));
    }

    /** Ends employment. Login deactivation is orchestrated by the onboarding module. */
    @Transactional
    public Result<EmployeeDetailDto> offboard(UUID id, OffboardEmployeeRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Employee emp = employeeRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (emp == null) {
            return Result.failure(DomainError.notFound("EMP-002", "Employee not found."));
        }
        EmployeeEmploymentDetail detail = employmentRepository.findByEmployeeId(id).orElseGet(() -> {
            EmployeeEmploymentDetail fresh = new EmployeeEmploymentDetail();
            fresh.setTenantId(tenantId);
            fresh.setEmployeeId(id);
            fresh.setJoiningDate(clock.today(tenantId));
            return fresh;
        });
        EmployeeEnums.EmploymentStatus previous = detail.getEmploymentStatus();
        EmployeeEnums.EmploymentStatus next = req.targetStatus() != null ? req.targetStatus() : EmployeeEnums.EmploymentStatus.Resigned;
        detail.setEmploymentStatus(next);
        detail.setExitDate(req.resignationOrNoticeDate() != null ? req.resignationOrNoticeDate() : clock.today(tenantId));
        detail.setLastWorkingDay(req.lastWorkingDay());
        detail.setResignationReason(trim(req.resignationReason()));
        detail.setExitClearanceNotes(trim(req.exitClearanceNotes()));
        detail.setExitCleared(req.isExitCleared());
        employmentRepository.save(detail);

        recordStatusChange(tenantId, emp, previous, next, emp.getBranchId(), emp.getDepartmentId(), detail.getExitDate(),
            trim(req.resignationReason()));
        auditService.record(tenantId, "Employee", id, "Offboard", previous, next);
        return Result.success(assembler.toDetail(tenantId, emp));
    }

    private Result<Void> validateReferences(UUID tenantId, UUID employeeId, UUID branchId, UUID departmentId, UUID designationId, UUID managerId) {
        if (!organization.branchExists(tenantId, branchId) || !organization.departmentExists(tenantId, departmentId)
            || !organization.designationExists(tenantId, designationId)) {
            return Result.failure(DomainError.validation("EMP-005", "Invalid branch, department, or designation."));
        }
        if (managerId != null && (managerId.equals(employeeId) || !employeeRepository.existsByIdAndTenantId(managerId, tenantId))) {
            return Result.failure(DomainError.validation("EMP-013", "Reporting manager must be another employee of this organization."));
        }
        return Result.ok();
    }

    private static void applyPersonalDetails(EmployeePersonalDetail personal, PersonalDetailInput input) {
        personal.setDateOfBirth(input.dateOfBirth());
        personal.setPersonalEmail(trim(input.personalEmail()));
        personal.setContactNumber(trim(input.contactNumber()));
        personal.setAddress(trim(input.address()));
        personal.setEmergencyContactName(trim(input.emergencyContactName()));
        personal.setEmergencyContactPhone(trim(input.emergencyContactPhone()));
        personal.setEmergencyContactRelation(trim(input.emergencyContactRelation()));
    }

    private void recordStatusChange(UUID tenantId, Employee emp, EmployeeEnums.EmploymentStatus previous,
                                    EmployeeEnums.EmploymentStatus next, UUID previousBranch, UUID previousDepartment,
                                    LocalDate effectiveFrom, String reason) {
        EmployeeStatusHistory history = new EmployeeStatusHistory();
        history.setTenantId(tenantId);
        history.setEmployeeId(emp.getId());
        history.setPreviousStatus(previous);
        history.setNewStatus(next);
        history.setPreviousBranchId(previousBranch);
        history.setNewBranchId(emp.getBranchId());
        history.setPreviousDepartmentId(previousDepartment);
        history.setNewDepartmentId(emp.getDepartmentId());
        history.setEffectiveFrom(effectiveFrom);
        history.setReason(reason);
        statusHistoryRepository.save(history);
    }

    private static String trim(String value) {
        return value != null ? value.trim() : "";
    }

    private static String blankToNull(String value) {
        return value != null && !value.isBlank() ? value.trim() : null;
    }
}
