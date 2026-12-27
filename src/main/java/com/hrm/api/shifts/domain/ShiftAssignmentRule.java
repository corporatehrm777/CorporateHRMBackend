package com.hrm.api.shifts.domain;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Common contract of employee, department, branch and company shift assignments. An assignment
 * points either at a fixed shift or at a rotation (SHF-012), never both.
 */
public interface ShiftAssignmentRule {

    UUID getShiftId();

    UUID getRotationId();

    UUID getShiftPolicyId();

    LocalDate getEffectiveFrom();

    LocalDate getEffectiveTo();

    boolean isActive();

    /** The branch, department or employee the assignment applies to; {@code null} for the company default. */
    UUID getTargetId();

    default boolean covers(LocalDate date) {
        return isActive() && !date.isBefore(getEffectiveFrom()) && (getEffectiveTo() == null || !date.isAfter(getEffectiveTo()));
    }
}
