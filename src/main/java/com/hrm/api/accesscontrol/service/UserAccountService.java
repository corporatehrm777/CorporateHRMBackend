package com.hrm.api.accesscontrol.service;

import com.hrm.api.accesscontrol.domain.Permission;
import com.hrm.api.accesscontrol.domain.Role;
import com.hrm.api.accesscontrol.domain.RolePermission;
import com.hrm.api.accesscontrol.domain.User;
import com.hrm.api.accesscontrol.domain.UserRole;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.AccessGrant;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.LoginAccount;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.NewUserAccount;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.UserAccountDto;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.UserContact;
import com.hrm.api.accesscontrol.repository.PermissionRepository;
import com.hrm.api.accesscontrol.repository.RolePermissionRepository;
import com.hrm.api.accesscontrol.repository.RoleRepository;
import com.hrm.api.accesscontrol.repository.UserRepository;
import com.hrm.api.accesscontrol.repository.UserRoleRepository;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.platform.service.PlatformSettingsService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.persistence.IdCount;
import com.hrm.api.shared.security.RoleNames;
import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Public API of the access-control module and the only place where login accounts are created or
 * changed (tenant provisioning, onboarding, admin console and authentication all come through here).
 */
@Service
public class UserAccountService {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final PermissionRepository permissionRepository;
    private final RoleAssignmentPolicy roleAssignmentPolicy;
    private final PasswordPolicy passwordPolicy;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final PlatformSettingsService platformSettings;
    private final Clock clock;
    private final org.springframework.context.ApplicationEventPublisher events;

    public UserAccountService(
        UserRepository userRepository,
        UserRoleRepository userRoleRepository,
        RoleRepository roleRepository,
        RolePermissionRepository rolePermissionRepository,
        PermissionRepository permissionRepository,
        RoleAssignmentPolicy roleAssignmentPolicy,
        PasswordPolicy passwordPolicy,
        PasswordEncoder passwordEncoder,
        AuditService auditService,
        PlatformSettingsService platformSettings,
        Clock clock,
        org.springframework.context.ApplicationEventPublisher events
    ) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.roleRepository = roleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.permissionRepository = permissionRepository;
        this.roleAssignmentPolicy = roleAssignmentPolicy;
        this.passwordPolicy = passwordPolicy;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.platformSettings = platformSettings;
        this.clock = clock;
        this.events = events;
    }

    // ---- Commands ----------------------------------------------------------------------------

    @Transactional
    public Result<UserAccountDto> createAccount(NewUserAccount cmd) {
        String email = normalizeEmail(cmd.email());
        if (email.isEmpty()) {
            return Result.failure(DomainError.validation("ACL-009", "Email is required."));
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return Result.failure(DomainError.conflict("ACL-004", "User email '" + email + "' already exists."));
        }
        Result<Void> password = passwordPolicy.check(cmd.rawPassword());
        if (password.isFailure()) {
            return password.propagateFailure();
        }
        Result<List<Role>> roles = cmd.roleIds() == null || cmd.roleIds().isEmpty()
            ? Result.success(defaultEmployeeRole())
            : roleAssignmentPolicy.resolveAssignable(cmd.tenantId(), cmd.roleIds());
        if (roles.isFailure()) {
            return roles.propagateFailure();
        }

        User user = new User();
        user.setTenantId(cmd.tenantId());
        user.setEmployeeId(cmd.employeeId());
        user.setEmail(email);
        user.setFullName(cmd.fullName() == null ? email : cmd.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(cmd.rawPassword()));
        user.setActive(true);
        user.setMustChangePassword(cmd.mustChangePassword());
        userRepository.save(user);
        assignRoles(user, roles.getValue());

        auditService.record(cmd.tenantId(), "User", user.getId(), "Create", null,
            Map.of("email", email, "roles", roleNames(roles.getValue())));
        return Result.success(toDto(user));
    }

    @Transactional
    public Result<UserAccountDto> replaceRoles(UUID tenantId, UUID userId, List<UUID> roleIds) {
        Optional<User> found = userRepository.findByIdAndTenantId(userId, tenantId);
        if (found.isEmpty()) {
            return Result.failure(DomainError.notFound("ACL-005", "User not found."));
        }
        Result<List<Role>> roles = roleAssignmentPolicy.resolveAssignable(tenantId, roleIds);
        if (roles.isFailure()) {
            return roles.propagateFailure();
        }
        User user = found.get();
        List<String> before = rolesAndPermissions(user.getId()).roles();
        userRoleRepository.deleteAllByUserId(user.getId());
        userRoleRepository.flush();
        assignRoles(user, roles.getValue());
        auditService.record(tenantId, "User", userId, "UpdateRoles", before, roleNames(roles.getValue()));
        return Result.success(toDto(user));
    }

    @Transactional
    public Result<UserAccountDto> updateStatus(UUID tenantId, UUID userId, boolean active, boolean locked) {
        Optional<User> found = userRepository.findByIdAndTenantId(userId, tenantId);
        if (found.isEmpty()) {
            return Result.failure(DomainError.notFound("ACL-006", "User not found."));
        }
        User user = found.get();
        user.setActive(active);
        user.setLocked(locked);
        auditService.record(tenantId, "User", userId, "UpdateStatus", null, Map.of("isActive", active, "isLocked", locked));
        return Result.success(toDto(user));
    }

    @Transactional
    public Result<Void> changePassword(UUID userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return Result.failure(DomainError.notFound("Auth.UserNotFound", "User not found."));
        }
        if (currentPassword == null || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            return Result.failure(DomainError.validation("Auth.InvalidCurrentPassword", "Current password is incorrect."));
        }
        Result<Void> policy = passwordPolicy.check(newPassword);
        if (policy.isFailure()) {
            return policy;
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        auditService.record(user.getTenantId(), "User", userId, "ChangePassword", null, null);
        return Result.ok();
    }

    /** Administrator reset (ACL "manage technical access"): temporary password, unlock, forced change. */
    @Transactional
    public Result<UserAccountDto> resetPassword(UUID tenantId, UUID userId, String temporaryPassword) {
        User user = userRepository.findByIdAndTenantId(userId, tenantId).orElse(null);
        if (user == null) {
            return Result.failure(DomainError.notFound("ACL-005", "User not found."));
        }
        if (user.getId().equals(com.hrm.api.shared.security.CurrentUser.getUserIdOrNull())) {
            return Result.failure(DomainError.validation("ACL-010", "Use change password for your own account."));
        }
        Result<Void> policy = passwordPolicy.check(temporaryPassword);
        if (policy.isFailure()) {
            return policy.propagateFailure();
        }
        user.setPasswordHash(passwordEncoder.encode(temporaryPassword));
        user.setMustChangePassword(true);
        user.unlock();
        events.publishEvent(new com.hrm.api.accesscontrol.event.PasswordResetByAdminEvent(userId));
        auditService.record(tenantId, "User", userId, "AdminResetPassword", null, null);
        return Result.success(toDto(user));
    }

    /** Called on offboarding: the employee can no longer sign in. */
    @Transactional
    public int deactivateAccountsForEmployee(UUID tenantId, UUID employeeId) {
        List<User> users = userRepository.findAllByTenantIdAndEmployeeId(tenantId, employeeId);
        users.forEach(u -> u.setActive(false));
        if (!users.isEmpty()) {
            auditService.record(tenantId, "User", employeeId, "DeactivateForEmployee", null, users.size());
        }
        return users.size();
    }

    /** Outcome bookkeeping runs in its own transaction so a failed login is persisted. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordLoginOutcome(UUID userId, boolean success) {
        userRepository.findById(userId).ifPresent(user -> {
            if (success) {
                user.registerSuccessfulLogin(clock.instant());
            } else {
                var policy = platformSettings.current();
                user.registerFailedLogin(clock.instant(), policy.maxFailedLogins(), policy.lockoutDuration());
            }
        });
    }

    // ---- Queries -----------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Optional<LoginAccount> findLoginAccount(String email) {
        return userRepository.findByEmailIgnoreCase(normalizeEmail(email)).map(u -> new LoginAccount(
            u.getId(), u.getTenantId(), u.getEmployeeId(), u.getEmail(), u.getFullName(), u.getPasswordHash(),
            u.canSignIn(clock.instant()), u.isMustChangePassword()));
    }

    @Transactional(readOnly = true)
    public Optional<LoginAccount> findLoginAccount(UUID userId) {
        return userRepository.findById(userId).map(u -> new LoginAccount(
            u.getId(), u.getTenantId(), u.getEmployeeId(), u.getEmail(), u.getFullName(), u.getPasswordHash(),
            u.canSignIn(clock.instant()), u.isMustChangePassword()));
    }

    @Transactional(readOnly = true)
    public AccessGrant rolesAndPermissions(UUID userId) {
        List<UUID> roleIds = userRoleRepository.findAllByUserId(userId).stream().map(UserRole::getRoleId).toList();
        if (roleIds.isEmpty()) {
            return new AccessGrant(List.of(), List.of());
        }
        List<String> roles = roleRepository.findAllById(roleIds).stream().map(Role::getName).distinct().sorted().toList();
        List<UUID> permissionIds = rolePermissionRepository.findAllByRoleIdIn(roleIds).stream()
            .map(RolePermission::getPermissionId).distinct().toList();
        List<String> permissions = permissionIds.isEmpty() ? List.of()
            : permissionRepository.findAllById(permissionIds).stream().map(Permission::getCode).distinct().sorted().toList();
        return new AccessGrant(roles, permissions);
    }

    @Transactional(readOnly = true)
    public List<UserAccountDto> listAccounts(UUID tenantId) {
        List<User> users = userRepository.findAllByTenantIdOrderByFullNameAsc(tenantId);
        if (users.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<UUID>> rolesByUser = userRoleRepository.findAllByUserIdIn(users.stream().map(User::getId).toList())
            .stream().collect(Collectors.groupingBy(UserRole::getUserId, Collectors.mapping(UserRole::getRoleId, Collectors.toList())));
        Map<UUID, String> roleNames = roleRepository.findAllByTenantIdIsNullOrTenantIdOrderByNameAsc(tenantId).stream()
            .collect(Collectors.toMap(Role::getId, Role::getName));
        return users.stream().map(u -> toDto(u, rolesByUser.getOrDefault(u.getId(), List.of()).stream()
            .map(roleNames::get).filter(n -> n != null).sorted().toList())).toList();
    }

    @Transactional(readOnly = true)
    public List<UserContact> contactsForTenant(UUID tenantId) {
        return userRepository.findAllByTenantIdOrderByFullNameAsc(tenantId).stream().map(UserAccountService::toContact).toList();
    }

    @Transactional(readOnly = true)
    public List<UserContact> contactsForEmployees(UUID tenantId, Collection<UUID> employeeIds) {
        if (employeeIds.isEmpty()) {
            return List.of();
        }
        return userRepository.findAllByTenantIdAndEmployeeIdIn(tenantId, employeeIds).stream().map(UserAccountService::toContact).toList();
    }

    /** Active users of the tenant whose roles grant {@code permissionCode} (e.g. HR approvers). */
    @Transactional(readOnly = true)
    public List<UserContact> contactsWithPermission(UUID tenantId, String permissionCode) {
        List<UUID> permissionIds = permissionRepository.findAllByCodeIn(List.of(permissionCode)).stream().map(Permission::getId).toList();
        if (permissionIds.isEmpty()) {
            return List.of();
        }
        java.util.Set<UUID> roleIds = new java.util.HashSet<>();
        for (Role role : roleRepository.findAllByTenantIdIsNullOrTenantIdOrderByNameAsc(tenantId)) {
            boolean grants = rolePermissionRepository.findAllByRoleId(role.getId()).stream()
                .anyMatch(rp -> permissionIds.contains(rp.getPermissionId()));
            if (grants) {
                roleIds.add(role.getId());
            }
        }
        List<User> users = userRepository.findAllByTenantIdOrderByFullNameAsc(tenantId);
        Map<UUID, List<UserRole>> links = userRoleRepository.findAllByUserIdIn(users.stream().map(User::getId).toList()).stream()
            .collect(java.util.stream.Collectors.groupingBy(UserRole::getUserId));
        return users.stream()
            .filter(u -> u.isActive() && links.getOrDefault(u.getId(), List.of()).stream().anyMatch(l -> roleIds.contains(l.getRoleId())))
            .map(UserAccountService::toContact)
            .toList();
    }

    @Transactional(readOnly = true)
    public Optional<UUID> systemRoleId(String roleName) {
        return roleRepository.findByTenantIdIsNullAndName(roleName).map(Role::getId);
    }

    @Transactional(readOnly = true)
    public boolean emailExists(String email) {
        return userRepository.existsByEmailIgnoreCase(normalizeEmail(email));
    }

    /** Display names of users referenced by other modules (approvers, assignees, comment authors). */
    @Transactional(readOnly = true)
    public Map<UUID, String> displayNames(Collection<UUID> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, String> names = new java.util.HashMap<>();
        userRepository.findAllById(new java.util.HashSet<>(userIds)).forEach(u -> names.put(u.getId(), u.getFullName()));
        return names;
    }

    @Transactional(readOnly = true)
    public Map<UUID, Long> countUsersByTenant(Collection<UUID> tenantIds) {
        return tenantIds.isEmpty() ? Map.of() : IdCount.toMap(userRepository.countByTenantIds(tenantIds));
    }

    // ---- Helpers -----------------------------------------------------------------------------

    private void assignRoles(User user, List<Role> roles) {
        for (Role role : roles) {
            UserRole link = new UserRole();
            link.setTenantId(user.getTenantId());
            link.setUserId(user.getId());
            link.setRoleId(role.getId());
            userRoleRepository.save(link);
        }
    }

    private List<Role> defaultEmployeeRole() {
        return roleRepository.findByTenantIdIsNullAndName(RoleNames.EMPLOYEE).map(List::of).orElse(List.of());
    }

    private UserAccountDto toDto(User user) {
        return toDto(user, rolesAndPermissions(user.getId()).roles());
    }

    private static UserAccountDto toDto(User u, List<String> roles) {
        return new UserAccountDto(u.getId(), u.getTenantId(), u.getEmployeeId(), u.getEmail(), u.getFullName(),
            u.isActive(), u.isLocked(), u.getLastLoginAtUtc(), roles);
    }

    private static UserContact toContact(User u) {
        return new UserContact(u.getId(), u.getEmployeeId(), u.getEmail(), u.getFullName(), u.isActive());
    }

    private static List<String> roleNames(List<Role> roles) {
        return roles.stream().map(Role::getName).sorted().toList();
    }

    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
