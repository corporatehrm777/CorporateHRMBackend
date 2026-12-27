package com.hrm.api.shared.web;

import com.hrm.api.shared.domain.Result;
import java.net.URI;
import java.util.function.Function;
import org.springframework.http.ResponseEntity;

/**
 * Converts use-case results into typed HTTP responses. Failures are thrown as
 * {@code DomainException} and rendered by {@link GlobalExceptionHandler}, so controllers can
 * declare concrete response types (visible in the OpenAPI contract).
 */
public final class ResultResponseMapper {

    private ResultResponseMapper() {}

    /** 200 with body, or 204 when the use case returns no value. */
    public static <T> ResponseEntity<T> toResponse(Result<T> result) {
        T value = result.orElseThrow();
        return value == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(value);
    }

    /** 201 with a Location header built from the created value. */
    public static <T> ResponseEntity<T> toCreated(Result<T> result, Function<T, String> locationOf) {
        T value = result.orElseThrow();
        return ResponseEntity.created(URI.create(locationOf.apply(value))).body(value);
    }

    /** 201 with a fixed Location header. */
    public static <T> ResponseEntity<T> toCreated(Result<T> result, String location) {
        return toCreated(result, value -> location);
    }
}
