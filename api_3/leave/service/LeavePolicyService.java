package com.hrm.api.leave.service;

import com.hrm.api.employees.domain.EmployeeEnums;
import com.hrm.api.leave.domain.LeavePolicy;
import com.hrm.api.leave.domain.LeaveType;
import com.hrm.api.leave.dto.LeaveDtos.SaveLeavePolicyRequest;
import com.hrm.api.leave.dto.LeaveDtos.SaveLeaveTypeRequest;
import com.hrm.api.leave.dto.LeaveDtos.LeavePolicyDto;
import com.hrm.api.leave.dto.LeaveDtos.LeaveTypeDto;
import com.hrm.api.leave.repository.LeavePolicyRepository;
import com.hrm.api.leave.repository.LeaveTypeRepository;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.tenancy.TenantContext;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Leave types and policies, including which policy applies to a given employee. */
@Service
public class LeavePolicyService {

    private final LeaveTypeRepository leaveTypeRepository;
    private final LeavePolicyRepository leavePolicyRepository;
    private final AuditService auditService;

    public LeavePolicyService(LeaveTypeRepository leaveTypeRepository, LeavePolicyRepository leavePolicyRepository, AuditService auditService) {
        this.leaveTypeRepository = leaveTypeRepository;
        this.leavePolicyRepository = leavePolicyRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<LeaveTypeDto> getLeaveTypes() {
        return leaveTypeRepository.findAllByTenantIdOrderByNameAsc(TenantContext.requireTenantId()).stream()
            .map(LeavePolicyService::toTypeDto).toList();
    }

    @Transactional
    public Result<LeaveTypeDto> createLeaveType(SaveLeaveTypeRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (leaveTypeRepository.existsByTenantIdAndCode(tenantId, code)) {
            return Result.failure(DomainError.conflict("LEV-001", "Leave type code '" + code + "' already exists."));
        }
        LeaveType type = new LeaveType();
        type.setTenantId(tenantId);
        applyType(type, req, code);
        leaveTypeRepository.save(type);
        auditService.record(tenantId, "LeaveType", type.getId(), "Create", null, toTypeDto(type));
        return Result.success(toTypeDto(type));
    }

    @Transactional
    public Result<LeaveTypeDto> updateLeaveType(UUID id, SaveLeaveTypeRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        LeaveType type = leaveTypeRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (type == null) {
            return Result.failure(DomainError.notFound("LEV-002", "Leave type not found."));
        }
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (leaveTypeRepository.findByTenantIdAndCode(tenantId, code).filter(other -> !other.getId().equals(id)).isPresent()) {
            return Result.failure(DomainError.conflict("LEV-001", "Leave type code '" + code + "' already exists."));
        }
        LeaveTypeDto before = toTypeDto(type);
        applyType(type, req, code);
        LeaveTypeDto after = toTypeDto(type);
        auditService.record(tenantId, "LeaveType", id, "Update", before, after);
        return Result.success(after);
    }

    private static void applyType(LeaveType type, SaveLeaveTypeRequest req, String code) {
        type.setCode(code);
        type.setName(req.name().trim());
        type.setPaid(req.isPaid());
        type.setRequiresDocument(req.requiresDocument());
        type.setActive(req.isActive());
    }

    @Transactional(readOnly = true)
    public List<LeavePolicyDto> getPolicies() {
        UUID tenantId = TenantContext.requireTenantId();
        Map<UUID, String> typeNames = typesById(tenantId).values().stream().collect(Collectors.toMap(LeaveType::getId, LeaveType::getName));
        return leavePolicyRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .map(p -> toPolicyDto(p, typeNames.getOrDefault(p.getLeaveTypeId(), ""))).toList();
    }

    @Transactional
    public Result<LeavePolicyDto> createPolicy(SaveLeavePolicyRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        LeaveType type = leaveTypeRepository.findByIdAndTenantId(req.leaveTypeId(), tenantId).orElse(null);
        if (type == null) {
            return Result.failure(DomainError.notFound("LEV-002", "Leave type not found."));
        }
        if (hasTargetConflict(tenantId, null, req)) {
            return Result.failure(DomainError.conflict("LEV-023",
                "A policy for this leave type and employment type already exists; edit it instead."));
        }
        LeavePolicy p = new LeavePolicy();
        p.setTenantId(tenantId);
        applyPolicy(p, req);
        leavePolicyRepository.save(p);
        LeavePolicyDto dto = toPolicyDto(p, type.getName());
        auditService.record(tenantId, "LeavePolicy", p.getId(), "Create", null, dto);
        return Result.success(dto);
    }

    @Transactional
    public Result<LeavePolicyDto> updatePolicy(UUID id, SaveLeavePolicyRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        LeavePolicy p = leavePolicyRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (p == null) {
            return Result.failure(DomainError.notFound("LEV-024", "Leave policy not found."));
        }
        LeaveType type = leaveTypeRepository.findByIdAndTenantId(req.leaveTypeId(), tenantId).orElse(null);
        if (type == null) {
            return Result.failure(DomainError.notFound("LEV-002", "Leave type not found."));
        }
        if (hasTargetConflict(tenantId, id, req)) {
            return Result.failure(DomainError.conflict("LEV-023",
                "A policy for this leave type and employment type already exists; edit it instead."));
        }
        LeavePolicyDto before = toPolicyDto(p, type.getName());
        applyPolicy(p, req);
        LeavePolicyDto after = toPolicyDto(p, type.getName());
        auditService.record(tenantId, "LeavePolicy", id, "Update", before, after);
        return Result.success(after);
    }

    /** One policy per (leave type, employment type) keeps {@link #policyFor} unambiguous. */
    private boolean hasTargetConflict(UUID tenantId, UUID selfId, SaveLeavePolicyRequest req) {
        return leavePolicyRepository.findAllByTenantIdAndLeaveTypeId(tenantId, req.leaveTypeId()).stream()
            .anyMatch(other -> !other.getId().equals(selfId) && other.getApplicableEmploymentType() == req.applicableEmploymentType());
    }

    private static void applyPolicy(LeavePolicy p, SaveLeavePolicyRequest req) {
        p.setLeaveTypeId(req.leaveTypeId());
        p.setName(req.name().trim());
        p.setAnnualEntitlement(req.annualEntitlement());
        p.setAccrualFrequency(req.accrualFrequency());
        p.setMaxCarryForward(req.maxCarryForward());
        p.setAllowHalfDay(req.allowHalfDay());
        p.setAllowNegativeBalance(req.allowNegativeBalance());
        p.setAllowCancellationAfterApproval(req.allowCancellationAfterApproval());
        p.setApprovalLevels(req.approvalLevels());
        p.setMinNoticeDays(req.minNoticeDays());
        p.setApplicableEmploymentType(req.applicableEmploymentType());
        p.setRequireConfirmedProbation(req.requireConfirmedProbation());
        p.setCountWeeklyOffsAsLeave(req.countWeeklyOffsAsLeave());
        p.setCountHolidaysAsLeave(req.countHolidaysAsLeave());
    }

    /**
     * The policy for a leave type that applies to an employment type: a policy targeted at that
     * employment type wins over a generic one (no employment type).
     */
    @Transactional(readOnly = true)
    public Optional<LeavePolicy> policyFor(UUID tenantId, UUID leaveTypeId, EmployeeEnums.EmploymentType employmentType) {
        return leavePolicyRepository.findAllByTenantIdAndLeaveTypeId(tenantId, leaveTypeId).stream()
            .filter(p -> p.getApplicableEmploymentType() == null || p.getApplicableEmploymentType() == employmentType)
            .min(Comparator.comparing(p -> p.getApplicableEmploymentType() == null ? 1 : 0));
    }

    @Transactional(readOnly = true)
    public Optional<LeaveType> activeType(UUID tenantId, UUID leaveTypeId) {
        return leaveTypeRepository.findByIdAndTenantId(leaveTypeId, tenantId).filter(LeaveType::isActive);
    }

    @Transactional(readOnly = true)
    public Map<UUID, LeaveType> typesById(UUID tenantId) {
        return leaveTypeRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream().collect(Collectors.toMap(LeaveType::getId, t -> t));
    }

    @Transactional(readOnly = true)
    public List<LeavePolicy> policies(UUID tenantId) {
        return leavePolicyRepository.findAllByTenantIdOrderByNameAsc(tenantId);
    }

    static LeaveTypeDto toTypeDto(LeaveType t) {
        return new LeaveTypeDto(t.getId(), t.getCode(), t.getName(), t.isPaid(), t.isRequiresDocument(), t.isActive());
    }

    private static LeavePolicyDto toPolicyDto(LeavePolicy p, String typeName) {
        return new LeavePolicyDto(p.getId(), p.getLeaveTypeId(), typeName, p.getName(), p.getAnnualEntitlement(),
            p.getAccrualFrequency(), p.getMaxCarryForward(), p.isAllowHalfDay(), p.isAllowNegativeBalance(),
            p.isAllowCancellationAfterApproval(), p.getApprovalLevels(), p.getMinNoticeDays(),
            p.getApplicableEmploymentType(), p.isRequireConfirmedProbation(), p.isCountWeeklyOffsAsLeave(), p.isCountHolidaysAsLeave());
    }
}
