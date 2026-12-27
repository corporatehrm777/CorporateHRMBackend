package com.hrm.api.shared.web;

import com.hrm.api.shared.domain.DomainError;
import java.net.URI;
import java.time.Instant;
import org.slf4j.MDC;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

/**
 * Single factory for RFC 7807 bodies so every error response has the same shape:
 * {@code title} = machine-readable code, {@code detail} = human message, plus {@code code},
 * {@code correlationId} and {@code timestampUtc} extension members.
 */
public final class ProblemDetails {

    private static final String TYPE_PREFIX = "urn:hrm:problem:";

    private ProblemDetails() {}

    public static ProblemDetail create(HttpStatusCode status, String code, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(code);
        pd.setType(URI.create(TYPE_PREFIX + code));
        pd.setProperty("code", code);
        return enrich(pd);
    }

    public static ProblemDetail fromError(DomainError error) {
        return create(HttpStatusCode.valueOf(error.type().getHttpStatus()), error.code(), error.message());
    }

    public static ProblemDetail enrich(ProblemDetail pd) {
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        if (correlationId != null) {
            pd.setProperty("correlationId", correlationId);
        }
        pd.setProperty("timestampUtc", Instant.now().toString());
        return pd;
    }
}
