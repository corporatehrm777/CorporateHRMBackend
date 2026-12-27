package com.hrm.api.accesscontrol.service;

import com.hrm.api.accesscontrol.domain.Role;
import com.hrm.api.accesscontrol.repository.RoleRepository;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.security.RoleNames;
import com.hrm.api.shared.tenancy.TenantContext;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Decides which roles may be granted to an account of a given tenant.
 * <ul>
 *   <li>Every role must exist and be either a global system role or owned by the same tenant.</li>
 *   <li>The platform {@code SuperAdmin} role can only be granted from platform (system) scope to a
 *       platform account (no tenant). A tenant administrator can never escalate to it.</li>
 * </ul>
 */
@Component
public class RoleAssignmentPolicy {

    private final RoleRepository roleRepository;

    public RoleAssignmentPolicy(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public Result<List<Role>> resolveAssignable(UUID accountTenantId, List<UUID> requestedRoleIds) {
        List<UUID> ids = List.copyOf(new LinkedHashSet<>(requestedRoleIds == null ? List.of() : requestedRoleIds));
        if (ids.isEmpty()) {
            return Result.success(List.of());
        }
        Map<UUID, Role> found = roleRepository.findAllById(ids).stream()
            .collect(Collectors.toMap(Role::getId, Function.identity()));
        boolean platformCaller = TenantContext.isSystemScope() && TenantContext.getTenantId() == null;
        for (UUID id : ids) {
            Role role = found.get(id);
            if (role == null || (role.getTenantId() != null && !role.getTenantId().equals(accountTenantId))) {
                return Result.failure(DomainError.validation("ACL-007", "Role " + id + " does not exist for this organization."));
            }
            if (RoleNames.SUPER_ADMIN.equals(role.getName()) && (!platformCaller || accountTenantId != null)) {
                return Result.failure(DomainError.forbidden("ACL-008", "The SuperAdmin role can only be granted by the platform to platform accounts."));
            }
        }
        return Result.success(ids.stream().map(found::get).toList());
    }

    /** Roles a tenant administrator may see and assign. */
    public boolean isVisibleToTenant(Role role) {
        return !RoleNames.SUPER_ADMIN.equals(role.getName());
    }
}
