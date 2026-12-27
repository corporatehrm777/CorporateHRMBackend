package com.hrm.api.biometrics.integration;

import tools.jackson.databind.JsonNode;
import com.hrm.api.biometrics.domain.BiometricApiConfiguration;
import com.hrm.api.biometrics.domain.BiometricEnums;
import com.hrm.api.biometrics.domain.PunchFieldMapping;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.security.OutboundUrlPolicy;
import java.net.URI;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Pulls punches from any vendor REST API described by a {@link PunchFieldMapping}. Every call
 * re-validates the target against the SSRF policy, uses bounded timeouts, and builds its client
 * from a cloned builder (the builder is mutable and shared, so mutating it could cross-wire tenants).
 */
@Component
public class GenericRestBiometricAdapter implements BiometricProviderAdapter {

    private final RestClient.Builder baseBuilder;
    private final OutboundUrlPolicy urlPolicy;
    private final PunchPayloadParser parser;

    public GenericRestBiometricAdapter(RestClient.Builder restClientBuilder, OutboundUrlPolicy urlPolicy, PunchPayloadParser parser,
                                       HrmProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.biometrics().connectTimeout());
        factory.setReadTimeout(properties.biometrics().readTimeout());
        this.baseBuilder = restClientBuilder.clone().requestFactory(factory);
        this.urlPolicy = urlPolicy;
        this.parser = parser;
    }

    @Override
    public BiometricEnums.BiometricProviderType providerType() {
        return BiometricEnums.BiometricProviderType.GenericRest;
    }

    @Override
    public boolean supportsPull() {
        return true;
    }

    @Override
    public PunchPayloadParser.ParseResult fetchPunches(BiometricApiConfiguration config, PunchFieldMapping mapping, String secret,
                                                       ZoneId deviceZone, LocalDate fromDate, LocalDate toDate) {
        URI base = urlPolicy.check(config.getBaseUrl()).orElseThrow();
        RestClient client = baseBuilder.clone().baseUrl(base.toString()).build();
        var spec = client.get().uri(u -> {
            var builder = u.path(mapping.punchesPath() == null ? "" : mapping.punchesPath());
            if (mapping.fromParam() != null && !mapping.fromParam().isBlank()) {
                builder = builder.queryParam(mapping.fromParam(), fromDate.toString());
            }
            if (mapping.toParam() != null && !mapping.toParam().isBlank()) {
                builder = builder.queryParam(mapping.toParam(), toDate.toString());
            }
            return builder.build();
        });
        if (secret != null && !secret.isBlank()) {
            spec = switch (config.getAuthType()) {
                case BearerToken -> spec.header("Authorization", "Bearer " + secret);
                case ApiKeyHeader -> spec.header(config.getApiKeyHeaderName(), secret);
                case Basic -> spec.header("Authorization", "Basic " + secret);
                case None -> spec;
            };
        }
        JsonNode body = spec.retrieve().body(JsonNode.class);
        if (body == null) {
            return new PunchPayloadParser.ParseResult(java.util.List.of(), 0);
        }
        return parser.parse(body, mapping, deviceZone);
    }
}
