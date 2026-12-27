package com.hrm.api.shared.domain;

import java.util.Optional;
import java.util.function.Function;

/**
 * Outcome of a use case: either a value or a typed {@link DomainError}.
 * Expected business failures travel as values; {@link #orElseThrow()} converts them into a
 * {@link DomainException} that the web layer maps to RFC 7807 problem details.
 */
public final class Result<T> {

    private final T value;
    private final boolean success;
    private final DomainError error;

    private Result(T value, boolean success, DomainError error) {
        this.value = value;
        this.success = success;
        this.error = error;
    }

    public static <T> Result<T> success(T value) {
        return new Result<>(value, true, DomainError.NONE);
    }

    public static Result<Void> ok() {
        return new Result<>(null, true, DomainError.NONE);
    }

    public static <T> Result<T> failure(DomainError error) {
        return new Result<>(null, false, error);
    }

    /** Success with the present value, or a failure with {@code ifMissing} (typically a not-found error). */
    public static <T> Result<T> of(Optional<T> value, DomainError ifMissing) {
        return value.map(Result::success).orElseGet(() -> Result.failure(ifMissing));
    }

    /** A failure when {@code violated} is true, otherwise success; used for guard clauses. */
    public static Result<Void> unless(boolean violated, DomainError error) {
        return violated ? Result.failure(error) : Result.ok();
    }

    public boolean isSuccess() {
        return success;
    }

    public boolean isFailure() {
        return !success;
    }

    public T getValue() {
        if (!success) {
            throw new IllegalStateException("Cannot access value on failed Result: " + error.code());
        }
        return value;
    }

    public DomainError getError() {
        return error;
    }

    /** Returns the value or throws {@link DomainException} carrying the error. */
    public T orElseThrow() {
        if (!success) {
            throw new DomainException(error);
        }
        return value;
    }

    public <R> Result<R> map(Function<? super T, ? extends R> mapper) {
        return success ? Result.success(mapper.apply(value)) : Result.failure(error);
    }

    /** Chains a use-case step that can itself fail; the first failure short-circuits. */
    public <R> Result<R> flatMap(Function<? super T, Result<R>> next) {
        return success ? next.apply(value) : Result.failure(error);
    }

    /** Re-types a failed result; only valid on failures. */
    public <R> Result<R> propagateFailure() {
        if (success) {
            throw new IllegalStateException("propagateFailure() called on a successful Result");
        }
        return Result.failure(error);
    }
}
