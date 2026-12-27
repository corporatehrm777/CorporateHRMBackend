package com.hrm.api.shifts.service;

import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shifts.domain.CompanyDefaultShift;
import com.hrm.api.shifts.domain.Shift;
import com.hrm.api.shifts.domain.ShiftEnums;
import com.hrm.api.shifts.domain.ShiftPolicy;
import com.hrm.api.shifts.domain.WeeklyOffConfiguration;
import com.hrm.api.shifts.repository.CompanyDefaultShiftRepository;
import com.hrm.api.shifts.repository.ShiftPolicyRepository;
import com.hrm.api.shifts.repository.ShiftRepository;
import com.hrm.api.shifts.repository.WeeklyOffConfigurationRepository;
import com.hrm.api.tenants.event.TenantCreatedEvent;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Locale;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Gives every new tenant a working attendance setup from {@code hrm.provisioning}: the default
 * attendance policy, the default shift assigned as company default (BR-005) and the company weekly
 * off. Everything is a normal tenant record the company can change afterwards.
 */
@Component
public class ShiftProvisioningListener {

    private final ShiftRepository shiftRepository;
    private final ShiftPolicyRepository policyRepository;
    private final CompanyDefaultShiftRepository companyShiftRepository;
    private final WeeklyOffConfigurationRepository weeklyOffRepository;
    private final HrmProperties.Provisioning provisioning;

    public ShiftProvisioningListener(
        ShiftRepository shiftRepository,
        ShiftPolicyRepository policyRepository,
        CompanyDefaultShiftRepository companyShiftRepository,
        WeeklyOffConfigurationRepository weeklyOffRepository,
        HrmProperties properties
    ) {
        this.shiftRepository = shiftRepository;
        this.policyRepository = policyRepository;
        this.companyShiftRepository = companyShiftRepository;
        this.weeklyOffRepository = weeklyOffRepository;
        this.provisioning = properties.provisioning();
        // Fail fast on a mistyped enum value instead of at the first tenant creation.
        ShiftEnums.ShortDayStatus.valueOf(provisioning.defaultShiftPolicy().shortDayStatus());
    }

    @EventListener
    public void onTenantCreated(TenantCreatedEvent event) {
        HrmProperties.Provisioning.PolicySeed ps = provisioning.defaultShiftPolicy();
        ShiftPolicy policy = new ShiftPolicy();
        policy.setTenantId(event.tenantId());
        policy.setName(ps.name());
        policy.setDefault(true);
        policy.setEarlyPunchWindowMinutes(ps.earlyPunchWindowMinutes());
        policy.setMaxShiftSpanHours(ps.maxShiftSpanHours());
        policy.setEarlyDepartureGraceMinutes(ps.earlyDepartureGraceMinutes());
        policy.setShortDayStatus(ShiftEnums.ShortDayStatus.valueOf(ps.shortDayStatus()));
        policy.setDeductConfiguredBreakIfNoBreakPunch(ps.deductConfiguredBreakIfNoBreakPunch());
        policy.setAllowMultipleBreaks(ps.allowMultipleBreaks());
        policy.setPunchesOverrideNonWorkingDay(ps.punchesOverrideNonWorkingDay());
        policy.setOvertimeThresholdHours(ps.overtimeThresholdHours());
        policyRepository.save(policy);

        HrmProperties.Provisioning.ShiftSeed seed = provisioning.defaultShift();
        if (seed != null) {
            Shift shift = new Shift();
            shift.setTenantId(event.tenantId());
            shift.setCode(seed.code().trim().toUpperCase(Locale.ROOT));
            shift.setName(seed.name());
            shift.setStartTime(seed.startTime());
            shift.setEndTime(seed.endTime());
            shift.setGracePeriodMinutes(seed.gracePeriodMinutes());
            shift.setBreakDurationMinutes(seed.breakDurationMinutes());
            shift.setExpectedWorkingHours(seed.expectedWorkingHours());
            shift.setMinHoursFullDay(seed.minHoursFullDay());
            shift.setMinHoursHalfDay(seed.minHoursHalfDay());
            shift.setMinHoursAbsentThreshold(seed.minHoursAbsentThreshold());
            shift.setOvernight(!seed.endTime().isAfter(seed.startTime()));
            shift.setActive(true);
            shiftRepository.save(shift);

            CompanyDefaultShift assignment = new CompanyDefaultShift();
            assignment.setTenantId(event.tenantId());
            assignment.setShiftId(shift.getId());
            assignment.setShiftPolicyId(policy.getId());
            assignment.setEffectiveFrom(event.createdOn());
            companyShiftRepository.save(assignment);
        }

        List<DayOfWeek> offDays = provisioning.weeklyOffDaysOrEmpty();
        WeeklyOffConfiguration weeklyOff = new WeeklyOffConfiguration();
        weeklyOff.setTenantId(event.tenantId());
        weeklyOff.setScopeLevel(ShiftEnums.ShiftAssignmentLevel.Company);
        weeklyOff.setSundayOff(offDays.contains(DayOfWeek.SUNDAY));
        weeklyOff.setMondayOff(offDays.contains(DayOfWeek.MONDAY));
        weeklyOff.setTuesdayOff(offDays.contains(DayOfWeek.TUESDAY));
        weeklyOff.setWednesdayOff(offDays.contains(DayOfWeek.WEDNESDAY));
        weeklyOff.setThursdayOff(offDays.contains(DayOfWeek.THURSDAY));
        weeklyOff.setFridayOff(offDays.contains(DayOfWeek.FRIDAY));
        weeklyOff.setSaturdayOff(offDays.contains(DayOfWeek.SATURDAY));
        weeklyOff.setAlternateSaturdayPattern(ShiftEnums.AlternateSaturdayPattern.None);
        weeklyOffRepository.save(weeklyOff);
    }
}
