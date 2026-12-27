package com.hrm.api.accesscontrol.service;

import com.hrm.api.accesscontrol.domain.Permission;
import com.hrm.api.accesscontrol.domain.Role;
import com.hrm.api.accesscontrol.domain.RolePermission;
import com.hrm.api.accesscontrol.domain.User;
import com.hrm.api.accesscontrol.domain.UserRole;
import com.hrm.api.accesscontrol.repository.PermissionRepository;
import com.hrm.api.accesscontrol.repository.RolePermissionRepository;
import com.hrm.api.accesscontrol.repository.RoleRepository;
import com.hrm.api.accesscontrol.repository.UserRepository;
import com.hrm.api.accesscontrol.repository.UserRoleRepository;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.security.PermissionsCatalog;
import com.hrm.api.shared.security.RoleNames;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Production bootstrap of RBAC, run on every start and idempotent:
 * <ol>
 *   <li>inserts permissions that are new in {@link PermissionsCatalog};</li>
 *   <li>creates missing system roles and grants each new permission to the system roles whose
 *       template includes it (existing grants are never removed, so admin changes survive);</li>
 *   <li>creates the first Super Admin from {@code hrm.bootstrap.*} when none exists.</li>
 * </ol>
 */
@Component
@Order(1)
@ConditionalOnProperty(name = "hrm.bootstrap.run-on-startup", havingValue = "true", matchIfMissing = true)
public class AccessControlBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AccessControlBootstrap.class);

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordPolicy passwordPolicy;
    private final PasswordEncoder passwordEncoder;
    private final HrmProperties.Bootstrap bootstrap;

    public AccessControlBootstrap(
        PermissionRepository permissionRepository,
        RoleRepository roleRepository,
        RolePermissionRepository rolePermissionRepository,
        UserRepository userRepository,
        UserRoleRepository userRoleRepository,
        PasswordPolicy passwordPolicy,
        PasswordEncoder passwordEncoder,
        HrmProperties properties
    ) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.passwordPolicy = passwordPolicy;
        this.passwordEncoder = passwordEncoder;
        this.bootstrap = properties.bootstrap();
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Map<String, Permission> permissions = new HashMap<>();
        permissionRepository.findAllByOrderByModuleAscCodeAsc().forEach(p -> permissions.put(p.getCode(), p));
        Set<String> newCodes = new HashSet<>();
        for (PermissionsCatalog.PermissionDef def : PermissionsCatalog.getAll()) {
            Permission p = permissions.get(def.code());
            if (p == null) {
                p = new Permission();
                p.setCode(def.code());
                newCodes.add(def.code());
            }
            p.setModule(def.module());
            p.setDescription(def.description());
            permissionRepository.save(p);
            permissions.put(def.code(), p);
        }

        for (SystemRoleCatalog.SystemRole template : SystemRoleCatalog.all()) {
            Role role = roleRepository.findByTenantIdIsNullAndName(template.name()).orElse(null);
            boolean created = role == null;
            if (created) {
                role = new Role();
                role.setName(template.name());
                role.setSystemRole(true);
            }
            role.setDescription(template.description());
            roleRepository.save(role);
            Set<java.util.UUID> granted = rolePermissionRepository.findAllByRoleId(role.getId()).stream()
                .map(RolePermission::getPermissionId).collect(Collectors.toSet());
            for (String code : template.permissions()) {
                Permission p = permissions.get(code);
                if (p != null && !granted.contains(p.getId()) && (created || newCodes.contains(code))) {
                    RolePermission link = new RolePermission();
                    link.setRoleId(role.getId());
                    link.setPermissionId(p.getId());
                    rolePermissionRepository.save(link);
                }
            }
        }
        ensureSuperAdmin();
    }

    private void ensureSuperAdmin() {
        Role superAdmin = roleRepository.findByTenantIdIsNullAndName(RoleNames.SUPER_ADMIN).orElseThrow();
        if (userRoleRepository.existsByRoleId(superAdmin.getId())) {
            return;
        }
        if (!bootstrap.hasAdmin()) {
            log.warn("No Super Admin exists. Set HRM_BOOTSTRAP_ADMIN_EMAIL and HRM_BOOTSTRAP_ADMIN_PASSWORD to create one.");
            return;
        }
        String email = bootstrap.adminEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.warn("Bootstrap admin email {} already belongs to a non-admin account; no Super Admin created.", email);
            return;
        }
        Result<Void> strength = passwordPolicy.check(bootstrap.adminPassword());
        if (strength.isFailure()) {
            throw new IllegalStateException("HRM_BOOTSTRAP_ADMIN_PASSWORD rejected: " + strength.getError().message());
        }
        User user = new User();
        user.setTenantId(null);
        user.setEmail(email);
        user.setFullName(bootstrap.adminFullName() == null || bootstrap.adminFullName().isBlank()
            ? email : bootstrap.adminFullName().trim());
        user.setPasswordHash(passwordEncoder.encode(bootstrap.adminPassword()));
        user.setActive(true);
        user.setMustChangePassword(true);
        userRepository.save(user);
        UserRole link = new UserRole();
        link.setTenantId(null);
        link.setUserId(user.getId());
        link.setRoleId(superAdmin.getId());
        userRoleRepository.save(link);
        log.info("Created bootstrap Super Admin {} (password change required at first login).", email);
    }
}
