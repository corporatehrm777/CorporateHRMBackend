package com.hrm.api.biometrics.domain;

public final class BiometricEnums {

    private BiometricEnums() {}

    /**
     * {@code GenericRest}: the server pulls punches from a vendor REST API described by a field mapping.
     * {@code WebhookPush}: devices or vendor middleware push signed punch batches (per-device secret).
     */
    public enum BiometricProviderType { GenericRest, WebhookPush }

    public enum BiometricAuthType { None, ApiKeyHeader, BearerToken, Basic }

    public enum SyncTriggerMode { Scheduled, Manual, Webhook, Retry, Import }

    public enum SyncLogStatus { Success, PartialFailure, Failed }

    /** How a vendor encodes punch timestamps. */
    public enum TimestampFormat { IsoInstant, IsoLocalDateTime, EpochSeconds, EpochMillis, Pattern }
}
