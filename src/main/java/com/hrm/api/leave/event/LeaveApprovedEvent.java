package com.hrm.api.leave.event;

import java.time.LocalDate;
import java.util.UUID;

/** Published when a leave application reaches final approval; attendance marks the days. */
public record LeaveApprovedEvent(UUID tenantId, UUID applicationId, UUID employeeId, LocalDate fromDate, LocalDate toDate, boolean halfDay) {}
