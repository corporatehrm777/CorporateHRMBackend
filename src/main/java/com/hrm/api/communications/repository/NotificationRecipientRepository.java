package com.hrm.api.communications.repository;

import com.hrm.api.communications.domain.NotificationRecipient;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRecipientRepository extends JpaRepository<NotificationRecipient, UUID> {

    Optional<NotificationRecipient> findByIdAndTenantIdAndUserId(UUID id, UUID tenantId, UUID userId);

    /** Inbox page, newest first (index ix_notification_recipients_tenant_user_created). */
    Page<NotificationRecipient> findByTenantIdAndUserIdAndInAppTrue(UUID tenantId, UUID userId, Pageable pageable);

    long countByTenantIdAndUserIdAndInAppTrueAndIsReadFalse(UUID tenantId, UUID userId);

    @Modifying
    @Query("update NotificationRecipient r set r.isRead = true, r.readAtUtc = :now "
        + "where r.tenantId = :tenantId and r.userId = :userId and r.isRead = false")
    int markAllRead(@Param("tenantId") UUID tenantId, @Param("userId") UUID userId, @Param("now") Instant now);
}
