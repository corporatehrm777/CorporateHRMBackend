package com.hrm.api.biometrics.integration;

import com.hrm.api.attendance.domain.AttendanceEnums.PunchEventType;
import com.hrm.api.biometrics.domain.BiometricEnums.TimestampFormat;
import com.hrm.api.biometrics.domain.PunchFieldMapping;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The documented HRM punch contract: {@code GET {baseUrl}/punches?from=YYYY-MM-DD&to=YYYY-MM-DD}
 * returning {@code [{biometricEmployeeCode, punchTimestampUtc (ISO-8601), eventType, deviceCode}]},
 * and the same records under {@code "punches"} for device pushes. Vendors with a different shape
 * are described by a custom {@link PunchFieldMapping} instead of code.
 */
public final class StandardPunchContract {

    private StandardPunchContract() {}

    public static PunchFieldMapping pull() {
        return new PunchFieldMapping("/punches", "from", "to", "", "biometricEmployeeCode", "punchTimestampUtc",
            TimestampFormat.IsoInstant, null, "eventType", eventNames(), "deviceCode");
    }

    public static PunchFieldMapping push() {
        return new PunchFieldMapping(null, null, null, "/punches", "biometricEmployeeCode", "punchTimestampUtc",
            TimestampFormat.IsoInstant, null, "eventType", eventNames(), "deviceCode");
    }

    private static Map<String, PunchEventType> eventNames() {
        return Arrays.stream(PunchEventType.values()).collect(Collectors.toMap(PunchEventType::name, Function.identity()));
    }
}
