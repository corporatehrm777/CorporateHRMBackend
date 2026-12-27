package com.hrm.api.biometrics.repository;

import com.hrm.api.biometrics.domain.BiometricEnums;
import com.hrm.api.biometrics.domain.BiometricSyncLog;

import java.time.Instant;
import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import com.hrm.api.shared.persistence.IdCount;

public interface BiometricSyncLogRepository extends JpaRepository<BiometricSyncLog, UUID> {

    java.util.Optional<BiometricSyncLog> findTopByTenantIdAndApiConfigurationIdAndTriggerModeInOrderByStartedAtUtcDesc(
        UUID tenantId, UUID apiConfigurationId, Collection<com.hrm.api.biometrics.domain.BiometricEnums.SyncTriggerMode> modes);

    List<BiometricSyncLog> findByTenantIdOrderByStartedAtUtcDesc(UUID tenantId, Pageable pageable);
    List<BiometricSyncLog> findAllByTenantIdAndStartedAtUtcBetweenOrderByStartedAtUtcDesc(UUID tenantId, Instant from, Instant to);
    Optional<BiometricSyncLog> findByIdAndTenantId(UUID id, UUID tenantId);

    @Query("""
        select l.tenantId as id, count(l) as total from BiometricSyncLog l
        where l.tenantId in :tenantIds and l.startedAtUtc >= :since and l.status <> :okStatus
        group by l.tenantId
        """)
    List<IdCount> countFailuresByTenant(@Param("tenantIds") Collection<UUID> tenantIds, @Param("since") Instant since,
                                        @Param("okStatus") BiometricEnums.SyncLogStatus okStatus);
}
