package com.hrm.api.communications.repository;

import com.hrm.api.communications.domain.Notification;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    List<Notification> findByTenantIdAndIdIn(UUID tenantId, Collection<UUID> ids);
}
