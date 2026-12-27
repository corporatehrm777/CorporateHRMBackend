package com.hrm.api.leave.service;

import com.hrm.api.holidays.service.HolidayService;
import com.hrm.api.shifts.dto.ShiftDtos.ResolvedShiftResult;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftSubject;
import com.hrm.api.shifts.service.ShiftResolutionService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Counts chargeable leave days. Weekly offs (including rotation rest days) and holidays inside the
 * period are excluded unless the policy's sandwich rules charge them (SRS 5.9 "Leave and holiday
 * precedence", BR-010).
 */
@Component
public class LeaveDayCalculator {

    private final ShiftResolutionService shiftResolution;
    private final HolidayService holidays;

    public LeaveDayCalculator(ShiftResolutionService shiftResolution, HolidayService holidays) {
        this.shiftResolution = shiftResolution;
        this.holidays = holidays;
    }

    public BigDecimal chargeableDays(UUID tenantId, ShiftSubject subject, LocalDate from, LocalDate to,
                                     boolean halfDay, boolean countWeeklyOffs, boolean countHolidays) {
        ShiftResolutionService.ResolutionContext context = shiftResolution.loadContext(tenantId);
        Map<Integer, Set<LocalDate>> holidayDates = new HashMap<>();
        Set<LocalDate> optional = holidays.selectedOptionalHolidayDates(tenantId, java.util.List.of(subject.employeeId()))
            .getOrDefault(subject.employeeId(), Set.of());
        int days = 0;
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            final int year = d.getYear();
            boolean holiday = holidayDates.computeIfAbsent(year, y -> holidays.mandatoryHolidayDates(tenantId, subject.branchId(), y)).contains(d)
                || optional.contains(d);
            ResolvedShiftResult resolved = ShiftResolutionService.resolve(context, subject, d);
            boolean weeklyOff = resolved.restDay() || ShiftResolutionService.isWeeklyOffDate(resolved.weeklyOff(), d);
            if ((holiday && !countHolidays) || (weeklyOff && !holiday && !countWeeklyOffs)) {
                continue;
            }
            days++;
        }
        if (halfDay) {
            return days == 0 ? BigDecimal.ZERO : new BigDecimal("0.50");
        }
        return BigDecimal.valueOf(days);
    }
}
