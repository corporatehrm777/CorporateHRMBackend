package com.hrm.api.shared.security;

import java.util.Set;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {

    public record HrmPrincipal(
        UUID userId,
        UUID tenantId,
        UUID employeeId,
        String email,
        String fullName,
        Set<String> roles,
        Set<String> permissions
    ) {
        public boolean isInRole(String role) {
            return roles.contains(role);
        }

        public boolean hasPermission(String permission) {
            return roles.contains(RoleNames.SUPER_ADMIN) || permissions.contains(permission);
        }
    }

    private CurrentUser() {}

    public static HrmPrincipal getPrincipalOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof HrmPrincipal principal) {
            return principal;
        }
        return null;
    }

    public static UUID getUserIdOrNull() {
        HrmPrincipal p = getPrincipalOrNull();
        return p != null ? p.userId() : null;
    }

    public static UUID getEmployeeIdOrNull() {
        HrmPrincipal p = getPrincipalOrNull();
        return p != null ? p.employeeId() : null;
    }

    public static String getEmailOrSystem() {
        HrmPrincipal p = getPrincipalOrNull();
        return p != null ? p.email() : "system";
    }

    public static boolean hasPermission(String permission) {
        HrmPrincipal p = getPrincipalOrNull();
        return p != null && p.hasPermission(permission);
    }

    public static boolean isInRole(String role) {
        HrmPrincipal p = getPrincipalOrNull();
        return p != null && p.isInRole(role);
    }
}
