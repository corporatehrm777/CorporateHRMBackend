package com.hrm.api.biometrics.integration;

import com.hrm.api.biometrics.domain.BiometricApiConfiguration;
import com.hrm.api.biometrics.domain.BiometricEnums;
import com.hrm.api.biometrics.domain.PunchFieldMapping;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Component;

/** Push-only provider: devices send signed batches to the device push endpoint; nothing is pulled. */
@Component
public class WebhookPushBiometricAdapter implements BiometricProviderAdapter {

    @Override
    public BiometricEnums.BiometricProviderType providerType() {
        return BiometricEnums.BiometricProviderType.WebhookPush;
    }

    @Override
    public boolean supportsPull() {
        return false;
    }

    @Override
    public PunchPayloadParser.ParseResult fetchPunches(BiometricApiConfiguration config, PunchFieldMapping mapping, String secret,
                                                       ZoneId deviceZone, LocalDate fromDate, LocalDate toDate) {
        return new PunchPayloadParser.ParseResult(List.of(), 0);
    }
}
