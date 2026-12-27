package com.hrm.api.biometrics.integration;

import com.hrm.api.biometrics.domain.BiometricApiConfiguration;
import com.hrm.api.biometrics.domain.BiometricEnums;
import com.hrm.api.biometrics.domain.PunchFieldMapping;
import java.time.LocalDate;
import java.time.ZoneId;

/** Strategy per provider type (ATT-INT-012); new vendors plug in as another implementation. */
public interface BiometricProviderAdapter {

    BiometricEnums.BiometricProviderType providerType();

    /** False for push-only providers, which never receive pull calls. */
    boolean supportsPull();

    PunchPayloadParser.ParseResult fetchPunches(
        BiometricApiConfiguration config,
        PunchFieldMapping mapping,
        String decryptedSecret,
        ZoneId deviceZone,
        LocalDate fromDate,
        LocalDate toDate
    );
}
