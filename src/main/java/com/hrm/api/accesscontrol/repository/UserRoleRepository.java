package com.hrm.api.accesscontrol.repository;

import com.hrm.api.accesscontrol.domain.UserRole;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRoleRepository extends JpaRepository<UserRole, UUID> {
    List<UserRole> findAllByUserId(UUID userId);
    List<UserRole> findAllByUserIdIn(Collection<UUID> userIds);
    void deleteAllByUserId(UUID userId);

    boolean existsByRoleId(UUID roleId);
}
