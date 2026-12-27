package com.hrm.api.shared.web;

import com.hrm.api.shared.domain.DomainException;
import jakarta.persistence.OptimisticLockException;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Maps every failure to an RFC 7807 body. Spring MVC's own exceptions (malformed JSON, type
 * mismatches, unsupported methods, missing routes) are handled by the base class with their
 * correct 4xx status instead of collapsing into 500.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ProblemDetail> handleDomain(DomainException ex) {
        return respond(ProblemDetails.fromError(ex.getError()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(AccessDeniedException ex) {
        return respond(ProblemDetails.create(HttpStatus.FORBIDDEN, "Access.Forbidden",
            "You do not have permission to perform this action."));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleAuthentication(AuthenticationException ex) {
        return respond(ProblemDetails.create(HttpStatus.UNAUTHORIZED, "Auth.Unauthenticated", "Authentication is required."));
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<ProblemDetail> handleTenantViolation(SecurityException ex) {
        log.warn("Tenant boundary violation: {}", ex.getMessage());
        return respond(ProblemDetails.create(HttpStatus.FORBIDDEN, "Tenant.AccessViolation", ex.getMessage()));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraintViolation(ConstraintViolationException ex) {
        List<Map<String, String>> errors = ex.getConstraintViolations().stream()
            .map(v -> Map.of("field", String.valueOf(v.getPropertyPath()), "message", v.getMessage()))
            .toList();
        ProblemDetail pd = ProblemDetails.create(HttpStatus.BAD_REQUEST, "Validation.Failed", firstMessage(errors));
        pd.setProperty("errors", errors);
        return respond(pd);
    }

    @ExceptionHandler({ObjectOptimisticLockingFailureException.class, OptimisticLockException.class})
    public ResponseEntity<ProblemDetail> handleOptimisticLock(Exception ex) {
        return respond(ProblemDetails.create(HttpStatus.CONFLICT, "Concurrency.Conflict",
            "The record was changed by another request. Reload and try again."));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleIntegrity(DataIntegrityViolationException ex) {
        log.warn("Data integrity violation: {}", ex.getMostSpecificCause().getMessage());
        return respond(ProblemDetails.create(HttpStatus.CONFLICT, "Data.Conflict",
            "The request conflicts with existing data."));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgument(IllegalArgumentException ex) {
        return respond(ProblemDetails.create(HttpStatus.BAD_REQUEST, "Request.Invalid", ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
        log.error("Unhandled exception", ex);
        return respond(ProblemDetails.create(HttpStatus.INTERNAL_SERVER_ERROR, "Server.Error",
            "An unexpected error occurred while processing the request."));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
        MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request
    ) {
        List<Map<String, String>> errors = ex.getBindingResult().getFieldErrors().stream()
            .map(f -> Map.of("field", f.getField(), "message", Objects.toString(f.getDefaultMessage(), "is invalid")))
            .toList();
        ProblemDetail pd = ProblemDetails.create(HttpStatus.BAD_REQUEST, "Validation.Failed", firstMessage(errors));
        pd.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(pd);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
        Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request
    ) {
        ResponseEntity<Object> response = super.handleExceptionInternal(ex, body, headers, status, request);
        if (response != null && response.getBody() instanceof ProblemDetail pd) {
            if (pd.getProperties() == null || !pd.getProperties().containsKey("code")) {
                pd.setProperty("code", "Request." + status.value());
            }
            ProblemDetails.enrich(pd);
        }
        return response;
    }

    private static String firstMessage(List<Map<String, String>> errors) {
        return errors.isEmpty() ? "Validation failed." : errors.getFirst().get("field") + ": " + errors.getFirst().get("message");
    }

    private static ResponseEntity<ProblemDetail> respond(ProblemDetail pd) {
        return ResponseEntity.status(pd.getStatus()).body(pd);
    }
}
