package com.hrm.api.accesscontrol.controller;

import com.hrm.api.accesscontrol.dto.AccessControlDtos.AuditLogDto;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.CreateRoleRequest;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.CreateUserAccountRequest;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.PermissionDto;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.RoleDto;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.ResetPasswordRequest;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.UpdateRolePermissionsRequest;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.UpdateRoleRequest;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.UpdateUserRolesRequest;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.UserAccountDto;
import com.hrm.api.accesscontrol.service.AccessControlService;
import com.hrm.api.shared.security.PermissionsCatalog.AccessControl;
import com.hrm.api.shared.security.PermissionsCatalog;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.web.PagedResult;
import com.hrm.api.shared.web.ResultResponseMapper;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/access-control")
public class AccessControlController {

    private final AccessControlService service;

    public AccessControlController(AccessControlService service) {
        this.service = service;
    }

    @GetMapping("/permissions")
    @RequiresPermission(AccessControl.READ)
    public List<PermissionDto> getPermissions() {
        return service.getPermissions();
    }

    @GetMapping("/roles")
    @RequiresPermission(AccessControl.READ)
    public List<RoleDto> getRoles() {
        return service.getRoles();
    }

    @PostMapping("/roles")
    @RequiresPermission(AccessControl.MANAGE)
    public ResponseEntity<RoleDto> createRole(@Valid @RequestBody CreateRoleRequest req) {
        return ResultResponseMapper.toCreated(service.createRole(req), role -> "/api/v1/access-control/roles/" + role.id());
    }

    @PutMapping("/roles/{roleId}")
    @RequiresPermission(PermissionsCatalog.AccessControl.MANAGE)
    public ResponseEntity<RoleDto> updateRole(@PathVariable UUID roleId, @Valid @RequestBody UpdateRoleRequest req) {
        return ResultResponseMapper.toResponse(service.updateRole(roleId, req));
    }

    @DeleteMapping("/roles/{roleId}")
    @RequiresPermission(PermissionsCatalog.AccessControl.MANAGE)
    public ResponseEntity<Void> deleteRole(@PathVariable UUID roleId) {
        return ResultResponseMapper.toResponse(service.deleteRole(roleId));
    }

    @PutMapping("/roles/{roleId}/permissions")
    @RequiresPermission(AccessControl.MANAGE)
    public ResponseEntity<RoleDto> updateRolePermissions(@PathVariable UUID roleId, @Valid @RequestBody UpdateRolePermissionsRequest req) {
        return ResultResponseMapper.toResponse(service.updateRolePermissions(roleId, req));
    }

    @GetMapping("/users")
    @RequiresPermission(AccessControl.READ)
    public List<UserAccountDto> getUsers() {
        return service.getUsers();
    }

    @PostMapping("/users")
    @RequiresPermission(AccessControl.MANAGE)
    public ResponseEntity<UserAccountDto> createUser(@Valid @RequestBody CreateUserAccountRequest req) {
        return ResultResponseMapper.toCreated(service.createUser(req), user -> "/api/v1/access-control/users/" + user.id());
    }

    @PutMapping("/users/{userId}/roles")
    @RequiresPermission(AccessControl.MANAGE)
    public ResponseEntity<UserAccountDto> updateUserRoles(@PathVariable UUID userId, @Valid @RequestBody UpdateUserRolesRequest req) {
        return ResultResponseMapper.toResponse(service.updateUserRoles(userId, req.roleIds()));
    }

    @PutMapping("/users/{userId}/status")
    @RequiresPermission(AccessControl.MANAGE)
    public ResponseEntity<UserAccountDto> updateUserStatus(
        @PathVariable UUID userId,
        @RequestParam boolean isActive,
        @RequestParam boolean isLocked
    ) {
        return ResultResponseMapper.toResponse(service.updateUserStatus(userId, isActive, isLocked));
    }

    @PostMapping("/users/{userId}/reset-password")
    @RequiresPermission(PermissionsCatalog.AccessControl.MANAGE)
    public ResponseEntity<UserAccountDto> resetPassword(@PathVariable UUID userId, @Valid @RequestBody ResetPasswordRequest req) {
        return ResultResponseMapper.toResponse(service.resetPassword(userId, req.temporaryPassword()));
    }

    @GetMapping("/audit-logs")
    @RequiresPermission(AccessControl.VIEW_AUDIT_LOGS)
    public PagedResult<AuditLogDto> getAuditLogs(
        @RequestParam(required = false) String entityName,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(required = false) Integer pageSize
    ) {
        return service.getAuditLogs(entityName, page, pageSize);
    }
}
