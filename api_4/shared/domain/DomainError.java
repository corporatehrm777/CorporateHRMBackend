package com.hrm.api.shared.domain;

public record DomainError(String code, String message, ErrorType type) {

    public static final DomainError NONE = new DomainError("", "", ErrorType.VALIDATION);

    public static DomainError validation(String code, String message) {
        return new DomainError(code, message, ErrorType.VALIDATION);
    }

    public static DomainError notFound(String code, String message) {
        return new DomainError(code, message, ErrorType.NOT_FOUND);
    }

    public static DomainError conflict(String code, String message) {
        return new DomainError(code, message, ErrorType.CONFLICT);
    }

    public static DomainError forbidden(String code, String message) {
        return new DomainError(code, message, ErrorType.FORBIDDEN);
    }

    public static DomainError unauthorized(String code, String message) {
        return new DomainError(code, message, ErrorType.UNAUTHORIZED);
    }

    public static DomainError external(String code, String message) {
        return new DomainError(code, message, ErrorType.EXTERNAL_INTEGRATION);
    }
}
