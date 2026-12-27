package com.hrm.api.accesscontrol.repository;

import com.hrm.api.accesscontrol.domain.Role;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, UUID> {
    Optional<Role> findByTenantIdIsNullAndName(String name);
    List<Role> findAllByTenantIdIsNull();
    List<Role> findAllByTenantIdIsNullOrTenantIdOrderByNameAsc(UUID tenantId);
    boolean existsByNameAndTenantIdIsNullOrNameAndTenantId(String n1, String n2, UUID tenantId);
}
