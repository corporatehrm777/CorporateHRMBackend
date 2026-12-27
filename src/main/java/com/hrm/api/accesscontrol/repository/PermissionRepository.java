package com.hrm.api.accesscontrol.repository;

import com.hrm.api.accesscontrol.domain.Permission;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PermissionRepository extends JpaRepository<Permission, UUID> {
    List<Permission> findAllByOrderByModuleAscCodeAsc();
    List<Permission> findAllByCodeIn(Collection<String> codes);
}
