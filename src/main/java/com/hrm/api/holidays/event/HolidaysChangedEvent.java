package com.hrm.api.holidays.event;

import java.time.LocalDate;
import java.util.UUID;

/** Published when holidays or calendar assignments change; attendance recalculates open records in the range. */
public record HolidaysChangedEvent(UUID tenantId, LocalDate from, LocalDate to) {}
