package com.hrm.api.attendance.service;

import com.hrm.api.attendance.domain.AttendanceEnums;
import com.hrm.api.attendance.domain.AttendanceEnums.AttendanceIntervalType;
import com.hrm.api.attendance.domain.AttendanceEnums.AttendanceStatus;
import com.hrm.api.shifts.domain.EffectiveShiftRules;
import com.hrm.api.shifts.domain.Shift;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Pure attendance calculation for one employee-day (SRS 5.3 - 5.12). Every threshold comes from
 * the effective shift and its attendance policy; nothing is hardcoded here.
 *
 * <ul>
 *   <li>Punches belong to the day when they fall between {@code shiftStart - earlyPunchWindow} and
 *       {@code max(shiftEnd, shiftStart + maxShiftSpan)}, so overnight shifts stay on their start date (BR-018).</li>
 *   <li>Work is the sum of chronological IN/OUT intervals; gaps between sessions count as breaks (5.6).</li>
 *   <li>Invalid or incomplete sequences are flagged, never dropped (5.7, 5.8, BR-017).</li>
 * </ul>
 */
@Component
public class AttendanceCalculationEngine {

    public record PunchInput(Instant timestampUtc, AttendanceEnums.PunchEventType eventType) {}

    public record IntervalOutput(
        int sequenceOrder,
        AttendanceIntervalType intervalType,
        Instant startUtc,
        Instant endUtc,
        int durationMinutes,
        String notes
    ) {}

    /** Leave applying to the day: none, a full day, or a half day. */
    public enum LeaveCoverage { NONE, FULL_DAY, HALF_DAY }

    /** Everything the engine needs to know about the day besides the punches. */
    public record DayContext(
        LocalDate attendanceDate,
        ZoneId zoneId,
        Shift shift,
        EffectiveShiftRules rules,
        boolean weeklyOff,
        boolean holiday,
        boolean rotationRestDay,
        LeaveCoverage leave,
        int debounceSeconds
    ) {}

    public record CalculationResult(
        Instant firstPunchInUtc,
        Instant lastPunchOutUtc,
        int grossMinutes,
        int breakMinutes,
        int netWorkingMinutes,
        int lateMinutes,
        int earlyDepartureMinutes,
        int overtimeMinutes,
        AttendanceStatus status,
        boolean isLateArrival,
        boolean isEarlyDeparture,
        boolean hasMissingPunch,
        boolean hasInvalidSequence,
        boolean hasConfigurationException,
        String exceptionNotes,
        List<IntervalOutput> intervals
    ) {}

    public CalculationResult calculate(DayContext day, List<PunchInput> allPunchesUtc) {
        if (day.leave() == LeaveCoverage.FULL_DAY) {
            return simple(AttendanceStatus.Leave, false, "Approved leave");
        }
        if (day.shift() == null) {
            return day.rotationRestDay()
                ? simple(AttendanceStatus.WeeklyOff, false, "Rotation rest day")
                : simple(AttendanceStatus.AttendanceException, true, "No effective shift assigned (BR-005).");
        }
        EffectiveShiftRules rules = day.rules();
        if (rules == null) {
            return simple(AttendanceStatus.AttendanceException, true, "No attendance policy configured for the shift.");
        }
        Shift shift = day.shift();
        LocalDateTime shiftStartLocal = LocalDateTime.of(day.attendanceDate(), shift.getStartTime());
        LocalDateTime shiftEndLocal = shift.isOvernight() || !shift.getEndTime().isAfter(shift.getStartTime())
            ? LocalDateTime.of(day.attendanceDate().plusDays(1), shift.getEndTime())
            : LocalDateTime.of(day.attendanceDate(), shift.getEndTime());
        Instant shiftStartUtc = shiftStartLocal.atZone(day.zoneId()).toInstant();
        Instant shiftEndUtc = shiftEndLocal.atZone(day.zoneId()).toInstant();
        Instant windowStartUtc = shiftStartLocal.minusMinutes(rules.earlyPunchWindowMinutes()).atZone(day.zoneId()).toInstant();
        Instant spanEndUtc = shiftStartLocal.plusHours(rules.maxShiftSpanHours()).atZone(day.zoneId()).toInstant();
        Instant windowEndUtc = spanEndUtc.isAfter(shiftEndUtc) ? spanEndUtc : shiftEndUtc;

        List<PunchInput> punches = debounce(allPunchesUtc.stream()
            .filter(p -> !p.timestampUtc().isBefore(windowStartUtc) && !p.timestampUtc().isAfter(windowEndUtc))
            .sorted(Comparator.comparing(PunchInput::timestampUtc))
            .toList(), Math.max(0, day.debounceSeconds()));

        boolean nonWorkingDay = day.holiday() || day.weeklyOff();
        AttendanceStatus nonWorkingStatus = day.holiday() ? AttendanceStatus.Holiday : AttendanceStatus.WeeklyOff;
        if (punches.isEmpty()) {
            if (nonWorkingDay) {
                return simple(nonWorkingStatus, false, day.holiday() ? "Holiday" : "Weekly off");
            }
            return day.leave() == LeaveCoverage.HALF_DAY
                ? simple(AttendanceStatus.Leave, false, "Half-day leave; no punches for the other half")
                : simple(AttendanceStatus.Absent, false, null);
        }

        Sessions sessions = Sessions.build(punches, rules.allowMultipleBreaks());
        List<String> notes = new ArrayList<>(sessions.notes);

        int spanMinutes = sessions.complete() ? minutesBetween(sessions.firstIn, sessions.lastOut) : sessions.workMinutes;
        int actualBreak = sessions.complete() ? Math.max(0, spanMinutes - sessions.workMinutes) : sessions.explicitBreakMinutes;
        int effectiveBreak = actualBreak;
        if (sessions.complete() && !sessions.sawExplicitBreak && rules.deductConfiguredBreakIfNoBreakPunch()
            && rules.breakDurationMinutes() > actualBreak && spanMinutes > rules.breakDurationMinutes()) {
            effectiveBreak = rules.breakDurationMinutes();
        }
        int netMinutes = sessions.complete() ? Math.max(0, spanMinutes - effectiveBreak) : sessions.workMinutes;

        int rawLate = sessions.firstIn != null && sessions.firstIn.isAfter(shiftStartUtc) ? minutesBetween(shiftStartUtc, sessions.firstIn) : 0;
        boolean isLate = rawLate > rules.gracePeriodMinutes();
        int rawEarly = sessions.lastOut != null && sessions.lastOut.isBefore(shiftEndUtc) ? minutesBetween(sessions.lastOut, shiftEndUtc) : 0;
        boolean isEarly = rawEarly > rules.earlyDepartureGraceMinutes();
        int lateMinutes = isLate ? rawLate : 0;
        int earlyMinutes = isEarly ? rawEarly : 0;
        // Minutes inside the grace windows do not count against the full-day threshold.
        int graceCredit = (isLate ? 0 : rawLate) + (isEarly ? 0 : rawEarly);

        AttendanceStatus status;
        if (!sessions.complete()) {
            status = AttendanceStatus.MissingPunch;
            notes.add("Missing matching punch");
        } else {
            status = classify(netMinutes + graceCredit, rules, day.leave() == LeaveCoverage.HALF_DAY);
            if (status == AttendanceStatus.Present && rules.lateHalfDayAfterMinutes() != null && lateMinutes > rules.lateHalfDayAfterMinutes()) {
                status = AttendanceStatus.HalfDay;
                notes.add("Late beyond " + rules.lateHalfDayAfterMinutes() + " minutes");
            }
            if (status == AttendanceStatus.Present && rules.earlyDepartureHalfDayAfterMinutes() != null
                && earlyMinutes > rules.earlyDepartureHalfDayAfterMinutes()) {
                status = AttendanceStatus.HalfDay;
                notes.add("Left early beyond " + rules.earlyDepartureHalfDayAfterMinutes() + " minutes");
            }
        }
        if (nonWorkingDay) {
            if (rules.punchesOverrideNonWorkingDay()) {
                notes.add(day.holiday() ? "Worked on holiday" : "Worked on weekly off");
            } else {
                status = nonWorkingStatus;
                notes.add("Punches recorded on a non-working day");
            }
        }
        int overtime = rules.overtimeThresholdMinutes() != null && sessions.complete()
            ? Math.max(0, netMinutes - rules.overtimeThresholdMinutes()) : 0;

        return new CalculationResult(
            sessions.firstIn, sessions.lastOut, spanMinutes, effectiveBreak, netMinutes,
            lateMinutes, earlyMinutes, overtime, status, isLate, isEarly,
            !sessions.complete(), sessions.invalid, false,
            notes.isEmpty() ? null : String.join("; ", notes),
            sessions.intervals);
    }

    /** Full-day / half-day / absent bands (SRS 5.9); a half-day leave covers half of the full-day requirement. */
    static AttendanceStatus classify(int creditedMinutes, EffectiveShiftRules rules, boolean halfDayLeave) {
        if (halfDayLeave) {
            return creditedMinutes >= rules.halfDayMinMinutes() ? AttendanceStatus.Present : AttendanceStatus.HalfDay;
        }
        if (creditedMinutes >= rules.fullDayMinMinutes()) {
            return AttendanceStatus.Present;
        }
        if (creditedMinutes >= rules.halfDayMinMinutes()) {
            return AttendanceStatus.HalfDay;
        }
        if (creditedMinutes < rules.absentBelowMinutes()) {
            return AttendanceStatus.Absent;
        }
        return switch (rules.shortDayStatus()) {
            case HalfDay -> AttendanceStatus.HalfDay;
            case Absent -> AttendanceStatus.Absent;
            case AttendanceException -> AttendanceStatus.AttendanceException;
        };
    }

    /** Chronological IN/OUT/break pairing (SRS 5.6, 5.7). */
    private static final class Sessions {
        Instant firstIn;
        Instant lastOut;
        int workMinutes;
        int explicitBreakMinutes;
        boolean sawExplicitBreak;
        boolean invalid;
        boolean openWork;
        boolean openBreak;
        final List<String> notes = new ArrayList<>();
        final List<IntervalOutput> intervals = new ArrayList<>();

        boolean complete() {
            return !openWork && !openBreak && firstIn != null && lastOut != null && !lastOut.isBefore(firstIn);
        }

        static Sessions build(List<PunchInput> punches, boolean allowMultipleBreaks) {
            Sessions s = new Sessions();
            Instant workStart = null;
            Instant breakStart = null;
            int breaks = 0;
            int seq = 1;
            for (PunchInput p : punches) {
                Instant t = p.timestampUtc();
                switch (p.eventType()) {
                    case In -> {
                        if (s.firstIn == null) {
                            s.firstIn = t;
                        }
                        if (workStart != null || breakStart != null) {
                            s.invalid = true;
                            s.notes.add("IN punch while a session or break is open");
                            s.intervals.add(new IntervalOutput(seq++, AttendanceIntervalType.Invalid, t, t, 0, "Unexpected IN"));
                        } else {
                            workStart = t;
                        }
                    }
                    case BreakOut -> {
                        s.sawExplicitBreak = true;
                        if (workStart == null) {
                            s.invalid = true;
                            s.notes.add("Break OUT without an active session");
                            s.intervals.add(new IntervalOutput(seq++, AttendanceIntervalType.Invalid, t, t, 0, "Unmatched break OUT"));
                        } else {
                            int dur = minutesBetween(workStart, t);
                            s.intervals.add(new IntervalOutput(seq++, AttendanceIntervalType.Work, workStart, t, dur, "Work"));
                            s.workMinutes += dur;
                            workStart = null;
                            breakStart = t;
                            if (++breaks > 1 && !allowMultipleBreaks) {
                                s.invalid = true;
                                s.notes.add("Multiple breaks are not allowed by the attendance policy");
                            }
                        }
                    }
                    case BreakIn -> {
                        s.sawExplicitBreak = true;
                        if (breakStart == null) {
                            s.invalid = true;
                            s.notes.add("Break IN without a matching break OUT");
                            s.intervals.add(new IntervalOutput(seq++, AttendanceIntervalType.Invalid, t, t, 0, "Unmatched break IN"));
                        } else {
                            int dur = minutesBetween(breakStart, t);
                            s.intervals.add(new IntervalOutput(seq++, AttendanceIntervalType.Break, breakStart, t, dur, "Break"));
                            s.explicitBreakMinutes += dur;
                            breakStart = null;
                            workStart = t;
                        }
                    }
                    case Out -> {
                        s.lastOut = t;
                        if (workStart == null) {
                            s.invalid = true;
                            s.notes.add("OUT punch without a matching IN");
                            s.intervals.add(new IntervalOutput(seq++, AttendanceIntervalType.Invalid, t, t, 0, "Unmatched OUT"));
                        } else {
                            int dur = minutesBetween(workStart, t);
                            s.intervals.add(new IntervalOutput(seq++, AttendanceIntervalType.Work, workStart, t, dur, "Work"));
                            s.workMinutes += dur;
                            workStart = null;
                        }
                    }
                }
            }
            s.openWork = workStart != null;
            s.openBreak = breakStart != null;
            return s;
        }
    }

    private static List<PunchInput> debounce(List<PunchInput> sorted, int debounceSeconds) {
        if (debounceSeconds <= 0 || sorted.size() <= 1) {
            return sorted;
        }
        List<PunchInput> out = new ArrayList<>();
        for (PunchInput p : sorted) {
            if (!out.isEmpty()) {
                PunchInput prev = out.getLast();
                long gap = Math.abs(Duration.between(prev.timestampUtc(), p.timestampUtc()).getSeconds());
                if (prev.eventType() == p.eventType() && gap < debounceSeconds) {
                    continue;
                }
            }
            out.add(p);
        }
        return out;
    }

    private static int minutesBetween(Instant start, Instant end) {
        return (int) Math.max(0, Duration.between(start, end).toMinutes());
    }

    private static CalculationResult simple(AttendanceStatus status, boolean configErr, String note) {
        return new CalculationResult(null, null, 0, 0, 0, 0, 0, 0, status, false, false, false, false, configErr, note, List.of());
    }

}
