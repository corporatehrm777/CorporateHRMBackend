package com.hrm.api.shared.tenancy;


import java.util.UUID;

public final class TenantContext {

    private static final ThreadLocal<State> HOLDER = ThreadLocal.withInitial(() -> new State(null, false));

    private record State(UUID tenantId, boolean systemScope) {}

    private TenantContext() {}

    public static UUID getTenantId() {
        return HOLDER.get().tenantId();
    }

    public static UUID requireTenantId() {
        UUID id = HOLDER.get().tenantId();
        if (id == null) {
            throw new SecurityException("No active tenant context was resolved.");
        }
        return id;
    }

    public static boolean isSystemScope() {
        return HOLDER.get().systemScope();
    }

    public static void setTenant(UUID tenantId, boolean systemScope) {
        HOLDER.set(new State(tenantId, systemScope));
    }

    /** Opaque copy of the current scope, used to restore it after scoped work. */
    public record Snapshot(UUID tenantId, boolean systemScope) {}

    public static Snapshot snapshot() {
        State state = HOLDER.get();
        return new Snapshot(state.tenantId(), state.systemScope());
    }

    public static void restore(Snapshot snapshot) {
        HOLDER.set(new State(snapshot.tenantId(), snapshot.systemScope()));
    }

    public static void clear() {
        HOLDER.remove();
    }

}
