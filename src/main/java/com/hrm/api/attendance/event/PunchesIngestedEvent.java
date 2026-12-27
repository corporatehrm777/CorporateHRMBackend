package com.hrm.api.attendance.event;

import java.time.LocalDate;
import java.util.UUID;

/** Raw punches were stored for [fromDate, toDate]; attendance is recalculated after commit ({@code employeeId} null = everyone). */
public record PunchesIngestedEvent(UUID tenantId, LocalDate fromDate, LocalDate toDate, UUID employeeId) {}
