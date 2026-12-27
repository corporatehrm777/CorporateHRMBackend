package com.hrm.api.shared.security;

import tools.jackson.databind.ObjectMapper;
import com.hrm.api.shared.web.ProblemDetails;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

/** The single 429 problem response used by every request limiter. */
final class RateLimitResponder {

    private final ObjectMapper mapper;

    RateLimitResponder(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    void reject(HttpServletResponse response, long retryAfterSeconds) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setHeader(HttpHeaders.RETRY_AFTER, Long.toString(retryAfterSeconds));
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        mapper.writeValue(response.getOutputStream(), ProblemDetails.create(
            HttpStatus.TOO_MANY_REQUESTS,
            "Request.RateLimited",
            "Too many requests. Try again later."));
    }
}
