package com.hrm.api.communications.repository;

import com.hrm.api.communications.domain.Announcement;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnnouncementRepository extends JpaRepository<Announcement, UUID> {

    java.util.Optional<Announcement> findByIdAndTenantId(UUID id, UUID tenantId);
    List<Announcement> findByTenantIdOrderByPublishedAtUtcDesc(UUID tenantId);
    List<Announcement> findByTenantIdAndIsPublishedTrueOrderByPublishedAtUtcDesc(UUID tenantId);
}
