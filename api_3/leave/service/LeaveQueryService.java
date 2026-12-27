package com.hrm.api.leave.service;

import com.hrm.api.leave.domain.LeaveApplication;
import com.hrm.api.leave.domain.LeaveType;
import com.hrm.api.leave.domain.LeaveEnums.LeaveApplicationStatus;
import com.hrm.api.leave.dto.LeaveDtos.LeaveApplicationDto;
import com.hrm.api.leave.dto.LeaveDtos.LeaveDay;
import com.hrm.api.leave.dto.LeaveDtos.LeaveTypeDto;
import com.hrm.api.leave.repository.LeaveApplicationRepository;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftSubject;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only public API of the leave module for attendance, payroll and analytics. */
@Service
public class LeaveQueryService {

    private final LeaveApplicationRepository applicationRepository;
    private final LeaveApplicationService applications;
    private final LeavePolicyService policies;
    private final LeaveDayCalculator dayCalculator;

    public LeaveQueryService(LeaveApplicationRepository applicationRepository, LeaveApplicationService applications, LeavePolicyService policies,
                             LeaveDayCalculator dayCalculator) {
        this.applicationRepository = applicationRepository;
        this.applications = applications;
        this.policies = policies;
        this.dayCalculator = dayCalculator;
    }

    /**
     * Approved leave per employee and day within [from, to] (one query for the whole batch), with
     * the sandwich-rule snapshot so attendance can keep weekly offs and holidays as they are.
     */
    @Transactional(readOnly = true)
    public Map<UUID, Map<LocalDate, LeaveDay>> approvedLeaveDays(UUID tenantId, Collection<UUID> employeeIds, LocalDate from, LocalDate to) {
        if (employeeIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, Map<LocalDate, LeaveDay>> out = new HashMap<>();
        for (LeaveApplication app : applicationRepository.findByTenantIdAndStatusAndEmployeeIdInAndToDateGreaterThanEqualAndFromDateLessThanEqual(
            tenantId, LeaveApplicationStatus.Approved, employeeIds, from, to)) {
            Map<LocalDate, LeaveDay> days = out.computeIfAbsent(app.getEmployeeId(), k -> new HashMap<>());
            LeaveDay day = new LeaveDay(app.isHalfDay(), app.isCountsWeeklyOffs(), app.isCountsHolidays());
            for (LocalDate d = max(app.getFromDate(), from); !d.isAfter(min(app.getToDate(), to)); d = d.plusDays(1)) {
                days.put(d, day);
            }
        }
        return out;
    }

    /**
     * Unpaid (loss-of-pay) leave per employee and chargeable day within [from, to]: 1 for a full day,
     * 0.5 for a half day. Days the policy does not charge (weekly offs, holidays) are left out, so payroll
     * deducts exactly what the leave ledger debited.
     */
    @Transactional(readOnly = true)
    public Map<UUID, Map<LocalDate, BigDecimal>> unpaidLeaveDays(UUID tenantId, Map<UUID, ShiftSubject> employees, LocalDate from, LocalDate to) {
        if (employees.isEmpty()) {
            return Map.of();
        }
        Map<UUID, LeaveType> types = policies.typesById(tenantId);
        Map<UUID, Map<LocalDate, BigDecimal>> out = new HashMap<>();
        for (LeaveApplication app : applicationRepository.findByTenantIdAndStatusAndEmployeeIdInAndToDateGreaterThanEqualAndFromDateLessThanEqual(
            tenantId, LeaveApplicationStatus.Approved, employees.keySet(), from, to)) {
            LeaveType type = types.get(app.getLeaveTypeId());
            if (type == null || type.isPaid()) {
                continue;
            }
            ShiftSubject subject = employees.get(app.getEmployeeId());
            Map<LocalDate, BigDecimal> days = out.computeIfAbsent(app.getEmployeeId(), k -> new HashMap<>());
            for (LocalDate d = max(app.getFromDate(), from); !d.isAfter(min(app.getToDate(), to)); d = d.plusDays(1)) {
                BigDecimal charged = dayCalculator.chargeableDays(tenantId, subject, d, d, app.isHalfDay(),
                    app.isCountsWeeklyOffs(), app.isCountsHolidays());
                if (charged.signum() > 0) {
                    days.merge(d, charged, BigDecimal::add);
                }
            }
        }
        return out;
    }

    @Transactional(readOnly = true)
    public List<LeaveApplicationDto> applicationsForEmployee(UUID tenantId, UUID employeeId) {
        return applications.toDtos(tenantId, applicationRepository.findByTenantIdAndEmployeeIdOrderByAppliedAtUtcDesc(tenantId, employeeId));
    }

    @Transactional(readOnly = true)
    public List<LeaveApplicationDto> applicationsOverlapping(UUID tenantId, LocalDate from, LocalDate to) {
        return applications.toDtos(tenantId,
            applicationRepository.findByTenantIdAndToDateGreaterThanEqualAndFromDateLessThanEqualOrderByFromDateDesc(tenantId, from, to));
    }

    @Transactional(readOnly = true)
    public long countByStatus(UUID tenantId, Collection<LeaveApplicationStatus> statuses) {
        return applicationRepository.countByTenantIdAndStatusIn(tenantId, statuses);
    }

    @Transactional(readOnly = true)
    public List<LeaveTypeDto> leaveTypes(UUID tenantId) {
        return policies.typesById(tenantId).values().stream().map(LeavePolicyService::toTypeDto).toList();
    }

    private static LocalDate max(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalDate min(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }
}
