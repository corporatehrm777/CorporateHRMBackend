package com.hrm.api.leave.event;

import java.time.LocalDate;
import java.util.UUID;

/** Published when an approved leave is cancelled; attendance reverts the affected days. */
public record LeaveCancelledEvent(UUID tenantId, UUID applicationId, UUID employeeId, LocalDate fromDate, LocalDate toDate) {}
