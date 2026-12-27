package com.hrm.api.communications.repository;

import com.hrm.api.communications.domain.AnnouncementTarget;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AnnouncementTargetRepository extends JpaRepository<AnnouncementTarget, UUID> {

    List<AnnouncementTarget> findByTenantIdAndAnnouncementIdIn(UUID tenantId, Collection<UUID> announcementIds);

    @Modifying
    @Query("delete from AnnouncementTarget t where t.tenantId = :tenantId and t.announcementId = :announcementId")
    void deleteAllForAnnouncement(@Param("tenantId") UUID tenantId, @Param("announcementId") UUID announcementId);
}
