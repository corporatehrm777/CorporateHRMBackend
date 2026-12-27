package com.hrm.api.biometrics.domain;

import com.hrm.api.attendance.domain.AttendanceEnums.PunchEventType;
import java.util.Map;

/**
 * How a vendor's JSON maps to punches (ATT-INT-012). {@code recordsPointer} is a JSON Pointer to the
 * array of records ("" for a top-level array); field names are JSON Pointers relative to a record.
 * {@code eventTypeValues} maps vendor event codes (e.g. "0", "checkin") to punch event types.
 */
public record PunchFieldMapping(
    String punchesPath,
    String fromParam,
    String toParam,
    String recordsPointer,
    String employeeCodeField,
    String timestampField,
    BiometricEnums.TimestampFormat timestampFormat,
    String timestampPattern,
    String eventTypeField,
    Map<String, PunchEventType> eventTypeValues,
    String deviceCodeField
) {}
