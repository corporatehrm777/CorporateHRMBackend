package com.hrm.api.accesscontrol.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AccessControlDtos {

    private AccessControlDtos() {}

    // ---- HTTP contract -------------------------------------------------------------------

    public record PermissionDto(UUID id, String code, String module, String description) {}

    public record RoleDto(UUID id, UUID tenantId, String name, String description, boolean isSystemRole, List<String> permissions) {}

    public record CreateRoleRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 300) String description,
        List<@NotBlank String> permissionCodes
    ) {}

    public record UpdateRoleRequest(@NotBlank @Size(max = 100) String name, @Size(max = 300) String description) {}

    /** Administrator reset: the user must change the temporary password at next sign-in. */
    public record ResetPasswordRequest(@NotBlank @Size(max = 256) String temporaryPassword) {
        @Override
        public String toString() {
            return "ResetPasswordRequest[***]";
        }
    }

    public record UpdateRolePermissionsRequest(@NotNull List<@NotBlank String> permissionCodes) {}

    public record UserAccountDto(
        UUID id,
        UUID tenantId,
        UUID employeeId,
        String email,
        String fullName,
        boolean isActive,
        boolean isLocked,
        Instant lastLoginAtUtc,
        List<String> roles
    ) {}

    public record CreateUserAccountRequest(
        @NotBlank @Email @Size(max = 200) String email,
        @NotBlank @Size(max = 200) String fullName,
        @NotBlank @Size(max = 256) String password,
        UUID employeeId,
        List<@NotNull UUID> roleIds
    ) {}

    public record UpdateUserRolesRequest(@NotNull List<@NotNull UUID> roleIds) {}

    public record AuditLogDto(
        UUID id,
        UUID tenantId,
        UUID actorUserId,
        String actorEmail,
        String entityName,
        String entityId,
        String action,
        String oldValuesJson,
        String newValuesJson,
        String correlationId,
        Instant timestampUtc
    ) {}

    // ---- Module API (used by other features through UserAccountService) ----------------

    /** Command for creating a login account; {@code roleIds} empty means the default Employee role. */
    public record NewUserAccount(
        UUID tenantId,
        UUID employeeId,
        String email,
        String fullName,
        String rawPassword,
        List<UUID> roleIds,
        boolean mustChangePassword
    ) {
        @Override
        public String toString() {
            return "NewUserAccount[tenantId=" + tenantId + ", email=" + email + ", roles=" + roleIds + "]";
        }
    }

    /** Credentials view used only by the auth module. */
    public record LoginAccount(
        UUID userId,
        UUID tenantId,
        UUID employeeId,
        String email,
        String fullName,
        String passwordHash,
        boolean canSignIn,
        boolean mustChangePassword
    ) {
        @Override
        public String toString() {
            return "LoginAccount[userId=" + userId + ", email=" + email + "]";
        }
    }

    public record AccessGrant(List<String> roles, List<String> permissions) {}

    /** Recipient view for notifications. */
    public record UserContact(UUID userId, UUID employeeId, String email, String fullName, boolean isActive) {}
}
