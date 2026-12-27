package com.hrm.api.shared.tenancy;

import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.RoleNames;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class TenantResolutionFilter extends OncePerRequestFilter {

    public static final String TENANT_HEADER = "X-Tenant-Id";

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        try {
            var principal = CurrentUser.getPrincipalOrNull();
            if (principal != null) {
                boolean isSuperAdmin = principal.roles().contains(RoleNames.SUPER_ADMIN);
                if (isSuperAdmin) {
                    String header = request.getHeader(TENANT_HEADER);
                    UUID requestedTenant = tryParseUuid(header);
                    if (requestedTenant != null) {
                        TenantContext.setTenant(requestedTenant, false);
                    } else {
                        TenantContext.setTenant(principal.tenantId(), principal.tenantId() == null);
                    }
                } else {
                    // Non-SuperAdmin cannot override their JWT tenant via header (BR-002 / TEN-009)
                    TenantContext.setTenant(principal.tenantId(), false);
                }
            } else {
                TenantContext.setTenant(null, false);
            }

            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    private static UUID tryParseUuid(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(raw.trim());
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
