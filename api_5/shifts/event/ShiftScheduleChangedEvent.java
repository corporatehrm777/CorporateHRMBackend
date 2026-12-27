package com.hrm.api.shifts.event;

import com.hrm.api.shifts.domain.ShiftEnums.ShiftAssignmentLevel;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Published after a change that can alter the effective shift of employees (assignment created or
 * ended, shift or rotation edited, weekly off changed). The attendance module recalculates
 * non-finalized records in the window (SHF-018); finalized history is never touched (BR-015).
 *
 * @param level    scope of the change; {@code Company} means every employee of the tenant
 * @param targetId branch, department or employee id for narrower levels, otherwise {@code null}
 * @param from     first affected date
 * @param to       last affected date, or {@code null} for open-ended changes
 */
public record ShiftScheduleChangedEvent(UUID tenantId, ShiftAssignmentLevel level, UUID targetId, LocalDate from, LocalDate to) {}
