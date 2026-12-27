package com.hrm.api.accesscontrol.service;

import com.hrm.api.accesscontrol.domain.Permission;
import com.hrm.api.accesscontrol.domain.Role;
import com.hrm.api.accesscontrol.domain.RolePermission;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.AuditLogDto;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.CreateRoleRequest;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.CreateUserAccountRequest;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.NewUserAccount;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.PermissionDto;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.RoleDto;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.UpdateRolePermissionsRequest;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.UpdateRoleRequest;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.UserAccountDto;
import com.hrm.api.accesscontrol.repository.PermissionRepository;
import com.hrm.api.accesscontrol.repository.RolePermissionRepository;
import com.hrm.api.accesscontrol.repository.RoleRepository;
import com.hrm.api.accesscontrol.repository.UserRoleRepository;
import com.hrm.api.shared.audit.AuditLog;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.web.PagedResult;
import com.hrm.api.shared.web.Paging;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Admin console use cases: roles, permissions, user accounts and the audit trail. */
@Service
public class AccessControlService {

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final RoleAssignmentPolicy roleAssignmentPolicy;
    private final UserAccountService userAccountService;
    private final AuditService auditService;
    private final UserRoleRepository userRoleRepository;
    private final Paging paging;

    public AccessControlService(
        PermissionRepository permissionRepository,
        RoleRepository roleRepository,
        RolePermissionRepository rolePermissionRepository,
        RoleAssignmentPolicy roleAssignmentPolicy,
        UserAccountService userAccountService,
        AuditService auditService,
        UserRoleRepository userRoleRepository,
        Paging paging
    ) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.roleAssignmentPolicy = roleAssignmentPolicy;
        this.userAccountService = userAccountService;
        this.auditService = auditService;
        this.userRoleRepository = userRoleRepository;
        this.paging = paging;
    }

    private List<String> permissionCodes(UUID roleId) {
        Map<UUID, String> codes = permissionRepository.findAll().stream().collect(Collectors.toMap(Permission::getId, Permission::getCode));
        return rolePermissionRepository.findAllByRoleId(roleId).stream().map(g -> codes.get(g.getPermissionId()))
            .filter(c -> c != null).sorted().toList();
    }

    @Transactional(readOnly = true)
    public List<PermissionDto> getPermissions() {
        return permissionRepository.findAllByOrderByModuleAscCodeAsc().stream()
            .map(p -> new PermissionDto(p.getId(), p.getCode(), p.getModule(), p.getDescription()))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<RoleDto> getRoles() {
        UUID tenantId = TenantContext.getTenantId();
        List<Role> roles = tenantId == null
            ? roleRepository.findAllByTenantIdIsNull()
            : roleRepository.findAllByTenantIdIsNullOrTenantIdOrderByNameAsc(tenantId).stream()
                .filter(roleAssignmentPolicy::isVisibleToTenant)
                .toList();
        if (roles.isEmpty()) {
            return List.of();
        }
        Map<UUID, String> permissionCodes = permissionRepository.findAll().stream()
            .collect(Collectors.toMap(Permission::getId, Permission::getCode));
        Map<UUID, List<RolePermission>> grants = rolePermissionRepository
            .findAllByRoleIdIn(roles.stream().map(Role::getId).toList()).stream()
            .collect(Collectors.groupingBy(RolePermission::getRoleId));
        return roles.stream().map(r -> toRoleDto(r, grants.getOrDefault(r.getId(), List.of()).stream()
            .map(g -> permissionCodes.get(g.getPermissionId())).filter(c -> c != null).sorted().toList())).toList();
    }

    @Transactional
    public Result<RoleDto> createRole(CreateRoleRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        String name = req.name().trim();
        if (roleRepository.existsByNameAndTenantIdIsNullOrNameAndTenantId(name, name, tenantId)) {
            return Result.failure(DomainError.conflict("ACL-001", "Role '" + name + "' already exists."));
        }
        Role role = new Role();
        role.setTenantId(tenantId);
        role.setName(name);
        role.setDescription(req.description() != null ? req.description().trim() : "");
        role.setSystemRole(false);
        roleRepository.save(role);
        List<String> codes = grantPermissions(role.getId(), req.permissionCodes());
        auditService.record(tenantId, "Role", role.getId(), "Create", null, Map.of("name", name, "permissions", codes));
        return Result.success(toRoleDto(role, codes));
    }

    @Transactional
    public Result<RoleDto> updateRolePermissions(UUID roleId, UpdateRolePermissionsRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Role role = roleRepository.findById(roleId).orElse(null);
        if (role == null || (role.getTenantId() != null && !tenantId.equals(role.getTenantId()))) {
            return Result.failure(DomainError.notFound("ACL-002", "Role not found."));
        }
        if (role.isSystemRole()) {
            return Result.failure(DomainError.forbidden("ACL-003", "System roles cannot be modified."));
        }
        rolePermissionRepository.deleteAllByRoleId(roleId);
        rolePermissionRepository.flush();
        List<String> codes = grantPermissions(roleId, req.permissionCodes());
        auditService.record(tenantId, "Role", roleId, "UpdatePermissions", null, codes);
        return Result.success(toRoleDto(role, codes));
    }

    @Transactional
    public Result<RoleDto> updateRole(UUID roleId, UpdateRoleRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Role role = roleRepository.findById(roleId).orElse(null);
        if (role == null || role.getTenantId() == null || !tenantId.equals(role.getTenantId())) {
            return Result.failure(DomainError.notFound("ACL-002", "Role not found."));
        }
        String name = req.name().trim();
        if (!name.equalsIgnoreCase(role.getName()) && roleRepository.existsByNameAndTenantIdIsNullOrNameAndTenantId(name, name, tenantId)) {
            return Result.failure(DomainError.conflict("ACL-001", "Role '" + name + "' already exists."));
        }
        String before = role.getName();
        role.setName(name);
        role.setDescription(req.description() != null ? req.description().trim() : "");
        List<String> codes = permissionCodes(roleId);
        auditService.record(tenantId, "Role", roleId, "Update", before, name);
        return Result.success(toRoleDto(role, codes));
    }

    /** Custom roles can be deleted once no user holds them; system roles are permanent. */
    @Transactional
    public Result<Void> deleteRole(UUID roleId) {
        UUID tenantId = TenantContext.requireTenantId();
        Role role = roleRepository.findById(roleId).orElse(null);
        if (role == null || role.getTenantId() == null || !tenantId.equals(role.getTenantId())) {
            return Result.failure(DomainError.notFound("ACL-002", "Role not found."));
        }
        if (userRoleRepository.existsByRoleId(roleId)) {
            return Result.failure(DomainError.conflict("ACL-011", "Role is assigned to users; reassign them before deleting it."));
        }
        rolePermissionRepository.deleteAllByRoleId(roleId);
        roleRepository.delete(role);
        auditService.record(tenantId, "Role", roleId, "Delete", role.getName(), null);
        return Result.ok();
    }

    /** Tenant users, or platform administrators when a Super Admin works without a tenant (SRS 3.1). */
    private static UUID accountScope() {
        return TenantContext.isSystemScope() && TenantContext.getTenantId() == null ? null : TenantContext.requireTenantId();
    }

    @Transactional(readOnly = true)
    public List<UserAccountDto> getUsers() {
        return userAccountService.listAccounts(accountScope());
    }

    @Transactional
    public Result<UserAccountDto> resetPassword(UUID userId, String temporaryPassword) {
        return userAccountService.resetPassword(accountScope(), userId, temporaryPassword);
    }

    @Transactional
    public Result<UserAccountDto> createUser(CreateUserAccountRequest req) {
        UUID tenantId = accountScope();
        return userAccountService.createAccount(new NewUserAccount(
            tenantId, req.employeeId(), req.email(), req.fullName(), req.password(),
            req.roleIds() == null ? List.of() : req.roleIds(), true));
    }

    @Transactional
    public Result<UserAccountDto> updateUserRoles(UUID userId, List<UUID> roleIds) {
        return userAccountService.replaceRoles(accountScope(), userId, roleIds);
    }

    @Transactional
    public Result<UserAccountDto> updateUserStatus(UUID userId, boolean isActive, boolean isLocked) {
        return userAccountService.updateStatus(accountScope(), userId, isActive, isLocked);
    }

    @Transactional(readOnly = true)
    public PagedResult<AuditLogDto> getAuditLogs(String entityName, int page, Integer pageSize) {
        UUID scope = TenantContext.isSystemScope() && TenantContext.getTenantId() == null ? null : TenantContext.requireTenantId();
        return PagedResult.from(
            auditService.search(scope, entityName, paging.of(page, pageSize, Sort.unsorted())),
            AccessControlService::toAuditDto);
    }

    private List<String> grantPermissions(UUID roleId, List<String> requestedCodes) {
        if (requestedCodes == null || requestedCodes.isEmpty()) {
            return List.of();
        }
        List<Permission> permissions = permissionRepository.findAllByCodeIn(requestedCodes);
        for (Permission p : permissions) {
            RolePermission grant = new RolePermission();
            grant.setRoleId(roleId);
            grant.setPermissionId(p.getId());
            rolePermissionRepository.save(grant);
        }
        return permissions.stream().map(Permission::getCode).sorted().toList();
    }

    private static RoleDto toRoleDto(Role role, List<String> permissionCodes) {
        return new RoleDto(role.getId(), role.getTenantId(), role.getName(), role.getDescription(), role.isSystemRole(), permissionCodes);
    }

    private static AuditLogDto toAuditDto(AuditLog l) {
        return new AuditLogDto(l.getId(), l.getTenantId(), l.getActorUserId(), l.getActorEmail(), l.getEntityName(),
            l.getEntityId(), l.getAction(), l.getOldValuesJson(), l.getNewValuesJson(), l.getCorrelationId(), l.getTimestampUtc());
    }
}
