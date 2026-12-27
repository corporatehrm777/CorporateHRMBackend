package com.hrm.api.accesscontrol.repository;

import com.hrm.api.accesscontrol.domain.User;
import com.hrm.api.shared.persistence.IdCount;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByIdAndTenantId(UUID id, UUID tenantId);

    List<User> findAllByTenantIdOrderByFullNameAsc(UUID tenantId);

    List<User> findAllByTenantIdAndEmployeeId(UUID tenantId, UUID employeeId);

    List<User> findAllByTenantIdAndEmployeeIdIn(UUID tenantId, Collection<UUID> employeeIds);

    @Query("select u.tenantId as id, count(u) as total from User u where u.tenantId in :tenantIds group by u.tenantId")
    List<IdCount> countByTenantIds(@Param("tenantIds") Collection<UUID> tenantIds);
}
