package com.hrm.api.shared.domain;

/** Unchecked carrier for a {@link DomainError}; mapped to problem details by the global handler. */
public class DomainException extends RuntimeException {

    private final transient DomainError error;

    public DomainException(DomainError error) {
        super(error.message());
        this.error = error;
    }

    public DomainError getError() {
        return error;
    }
}
