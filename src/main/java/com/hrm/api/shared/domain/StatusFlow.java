package com.hrm.api.shared.domain;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Allowed status transitions of a workflow (payroll runs, claims, tickets, applications, reviews).
 * One definition per workflow replaces scattered {@code if (status != X)} checks.
 *
 * @param <S> the workflow's status enum
 */
public final class StatusFlow<S extends Enum<S>> {

    private final Class<S> type;
    private final Map<S, Set<S>> allowed;

    private StatusFlow(Class<S> type, Map<S, Set<S>> allowed) {
        this.type = type;
        this.allowed = allowed;
    }

    public static <S extends Enum<S>> Builder<S> of(Class<S> type) {
        return new Builder<>(type);
    }

    public boolean allows(S from, S to) {
        return allowed.getOrDefault(from, Set.of()).contains(to);
    }

    /** Statuses reachable from {@code from} in one step, in declaration order (drives UI status menus). */
    public List<S> next(S from) {
        return allowed.getOrDefault(from, Set.of()).stream().sorted().toList();
    }

    /** Statuses that accept no further transition. */
    public boolean isTerminal(S status) {
        return allowed.getOrDefault(status, Set.of()).isEmpty();
    }

    /** Conflict error when {@code from -> to} is not part of the workflow. */
    public Result<Void> check(S from, S to, String errorCode) {
        return Result.unless(!allows(from, to), DomainError.conflict(errorCode,
            type.getSimpleName() + " cannot move from " + from + " to " + to + "."));
    }

    public static final class Builder<S extends Enum<S>> {
        private final Class<S> type;
        private final Map<S, Set<S>> allowed;

        private Builder(Class<S> type) {
            this.type = type;
            this.allowed = new EnumMap<>(type);
        }

        @SafeVarargs
        public final Builder<S> allow(S from, S... to) {
            Set<S> targets = allowed.computeIfAbsent(from, k -> EnumSet.noneOf(type));
            targets.addAll(Set.of(to));
            return this;
        }

        public StatusFlow<S> build() {
            Map<S, Set<S>> copy = new EnumMap<>(type);
            allowed.forEach((k, v) -> copy.put(k, Set.copyOf(v)));
            return new StatusFlow<>(type, Map.copyOf(copy));
        }
    }
}
