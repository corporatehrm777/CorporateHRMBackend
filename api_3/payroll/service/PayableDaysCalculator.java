package com.hrm.api.payroll.service;

import com.hrm.api.attendance.domain.AttendanceEnums.AttendanceStatus;
import com.hrm.api.payroll.domain.PayrollEnums.PayDayBasis;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Pure loss-of-pay calculation for one employee and payroll period (no I/O). Every rule comes from the
 * company's payroll settings; attendance statuses and unpaid leave are inputs prepared by the service.
 */
public final class PayableDaysCalculator {

    private static final BigDecimal ONE = BigDecimal.ONE;

    private PayableDaysCalculator() {}

    /** Company rules that decide how much of a day is lost. */
    public record Rules(
        PayDayBasis basis,
        int fixedDaysPerMonth,
        BigDecimal halfDayLopFraction,
        boolean exceptionDaysPayable,
        boolean unrecordedDaysPayable
    ) {}

    /**
     * @param attendanceTracked false for employees exempt from attendance processing: only unpaid leave
     *                          and days outside employment cost pay
     * @param statuses          final attendance status per day (absent key = no record)
     * @param unpaidLeave       chargeable unpaid leave per day (1 or 0.5)
     */
    public record Input(
        LocalDate periodStart,
        LocalDate periodEnd,
        LocalDate employedFrom,
        LocalDate employedTo,
        boolean attendanceTracked,
        Map<LocalDate, AttendanceStatus> statuses,
        Map<LocalDate, BigDecimal> unpaidLeave
    ) {}

    public record Outcome(BigDecimal periodDays, BigDecimal payableDays, BigDecimal lopDays, List<String> warnings) {
        /** Share of the monthly amount that is earned, between 0 and 1. */
        public BigDecimal prorationFactor() {
            return periodDays.signum() == 0 ? BigDecimal.ZERO : payableDays.divide(periodDays, 6, RoundingMode.HALF_UP);
        }
    }

    public static Outcome calculate(Input in, Rules rules) {
        long calendarDays = ChronoUnit.DAYS.between(in.periodStart(), in.periodEnd()) + 1;
        BigDecimal basisDays = rules.basis() == PayDayBasis.FixedDays
            ? BigDecimal.valueOf(rules.fixedDaysPerMonth()) : BigDecimal.valueOf(calendarDays);
        BigDecimal lop = BigDecimal.ZERO;
        int notEmployed = 0;
        int unrecorded = 0;
        int exceptions = 0;
        for (LocalDate d = in.periodStart(); !d.isAfter(in.periodEnd()); d = d.plusDays(1)) {
            if (d.isBefore(in.employedFrom()) || (in.employedTo() != null && d.isAfter(in.employedTo()))) {
                notEmployed++;
                lop = lop.add(ONE);
                continue;
            }
            BigDecimal unpaid = in.unpaidLeave().getOrDefault(d, BigDecimal.ZERO).min(ONE);
            if (!in.attendanceTracked()) {
                lop = lop.add(unpaid);
                continue;
            }
            AttendanceStatus status = in.statuses().get(d);
            if (status == null) {
                unrecorded++;
                lop = lop.add(rules.unrecordedDaysPayable() ? unpaid : ONE);
                continue;
            }
            BigDecimal dayLop = switch (status) {
                case Absent -> ONE;
                case HalfDay -> rules.halfDayLopFraction().max(unpaid);
                case Leave -> unpaid;
                case MissingPunch, AttendanceException -> {
                    exceptions++;
                    yield rules.exceptionDaysPayable() ? unpaid : ONE;
                }
                case Present, WeeklyOff, Holiday, WorkFromHome, OnDuty -> unpaid;
            };
            lop = lop.add(dayLop);
        }
        // Fixed-day bases (e.g. 30) can be shorter or longer than the month: scale calendar LOP into the basis.
        if (rules.basis() == PayDayBasis.FixedDays && calendarDays != rules.fixedDaysPerMonth()) {
            lop = lop.multiply(basisDays).divide(BigDecimal.valueOf(calendarDays), 2, RoundingMode.HALF_UP);
        }
        lop = lop.min(basisDays).setScale(2, RoundingMode.HALF_UP);
        BigDecimal payable = basisDays.subtract(lop).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        List<String> warnings = new ArrayList<>();
        if (notEmployed > 0) {
            warnings.add(notEmployed + " day(s) outside the employment period.");
        }
        if (unrecorded > 0) {
            warnings.add(unrecorded + " day(s) without an attendance record" + (rules.unrecordedDaysPayable() ? " (paid)." : " (loss of pay)."));
        }
        if (exceptions > 0) {
            warnings.add(exceptions + " missing-punch or exception day(s)" + (rules.exceptionDaysPayable() ? " (paid until regularized)." : " (loss of pay)."));
        }
        return new Outcome(basisDays.setScale(2, RoundingMode.HALF_UP), payable, lop, List.copyOf(warnings));
    }
}
