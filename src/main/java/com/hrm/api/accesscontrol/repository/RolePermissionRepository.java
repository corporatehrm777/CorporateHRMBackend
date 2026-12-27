package com.hrm.api.accesscontrol.repository;

import com.hrm.api.accesscontrol.domain.RolePermission;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RolePermissionRepository extends JpaRepository<RolePermission, UUID> {
    List<RolePermission> findAllByRoleIdIn(Collection<UUID> roleIds);
    List<RolePermission> findAllByRoleId(UUID roleId);
    void deleteAllByRoleId(UUID roleId);
}
