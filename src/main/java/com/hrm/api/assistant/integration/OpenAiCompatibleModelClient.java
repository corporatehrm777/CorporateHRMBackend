package com.hrm.api.assistant.integration;

import tools.jackson.databind.JsonNode;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Chat-completions adapter ({@code POST {baseUrl}/chat/completions}). Endpoint, model and key come from
 * the server environment only, so tenants cannot redirect requests. HTTPS is required except for a local
 * model on loopback. Startup fails when the provider is selected but not fully configured.
 */
@Component
@ConditionalOnProperty(name = "hrm.assistant.provider", havingValue = "OPENAI_COMPATIBLE")
public class OpenAiCompatibleModelClient implements AssistantModelClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiCompatibleModelClient.class);

    private final RestClient client;
    private final String model;
    private final int maxOutputTokens;

    public OpenAiCompatibleModelClient(RestClient.Builder builder, HrmProperties properties) {
        HrmProperties.Assistant cfg = properties.assistant();
        if (isBlank(cfg.baseUrl()) || isBlank(cfg.model()) || isBlank(cfg.apiKey())) {
            throw new IllegalStateException("HRM_AI_BASE_URL, HRM_AI_MODEL and HRM_AI_API_KEY are required for the OPENAI_COMPATIBLE assistant.");
        }
        URI base = URI.create(cfg.baseUrl().trim());
        if (!"https".equalsIgnoreCase(base.getScheme()) && !("http".equalsIgnoreCase(base.getScheme()) && isLoopback(base.getHost()))) {
            throw new IllegalStateException("HRM_AI_BASE_URL must use HTTPS (plain HTTP is allowed only for a loopback model).");
        }
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(cfg.timeout());
        factory.setReadTimeout(cfg.timeout());
        String root = base.toString().endsWith("/") ? base.toString() : base + "/";
        this.client = builder.clone().requestFactory(factory).baseUrl(root)
            .defaultHeader("Authorization", "Bearer " + cfg.apiKey().trim()).build();
        this.model = cfg.model().trim();
        this.maxOutputTokens = cfg.maxOutputTokens();
    }

    @Override
    public Result<String> complete(String systemPrompt, String userPrompt) {
        Map<String, Object> body = Map.of(
            "model", model,
            "max_tokens", maxOutputTokens,
            "temperature", 0,
            "messages", List.of(Map.of("role", "system", "content", systemPrompt), Map.of("role", "user", "content", userPrompt)));
        try {
            JsonNode response = client.post().uri("chat/completions").contentType(MediaType.APPLICATION_JSON).body(body)
                .retrieve().body(JsonNode.class);
            JsonNode content = response == null ? null : response.path("choices").path(0).path("message").path("content");
            if (content == null || !content.isString() || content.asString().isBlank()) {
                return Result.failure(DomainError.external("AI-002", "The assistant returned no answer."));
            }
            return Result.success(content.asString().trim());
        } catch (RestClientException ex) {
            log.warn("Assistant model call failed: {}", ex.getClass().getSimpleName());
            return Result.failure(DomainError.external("AI-003", "The assistant is unavailable. Try again shortly."));
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static boolean isLoopback(String host) {
        if (host == null) {
            return false;
        }
        try {
            return "localhost".equals(host.toLowerCase(Locale.ROOT)) || InetAddress.getByName(host).isLoopbackAddress();
        } catch (UnknownHostException ex) {
            return false;
        }
    }
}
