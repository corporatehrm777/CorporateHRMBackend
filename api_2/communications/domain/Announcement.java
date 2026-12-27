package com.hrm.api.communications.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "announcements", indexes = @Index(name = "ix_announcements_tenant_published", columnList = "tenant_id, is_published, published_at_utc"))
public class Announcement extends TenantScopedEntity {

    @Column(name = "title", nullable = false, length = 200)
    private String title = "";

    @Column(name = "body", nullable = false, length = 4000)
    private String body = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 24)
    private CommunicationEnums.AnnouncementPriority priority = CommunicationEnums.AnnouncementPriority.Normal;

    @Column(name = "published_by_user_id", nullable = false)
    private UUID publishedByUserId;

    @Column(name = "published_at_utc", nullable = false)
    private Instant publishedAtUtc = Instant.now();

    @Column(name = "expires_at_utc")
    private Instant expiresAtUtc;

    @Column(name = "is_published", nullable = false)
    private boolean isPublished = true;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public CommunicationEnums.AnnouncementPriority getPriority() { return priority; }
    public void setPriority(CommunicationEnums.AnnouncementPriority priority) { this.priority = priority; }
    public UUID getPublishedByUserId() { return publishedByUserId; }
    public void setPublishedByUserId(UUID publishedByUserId) { this.publishedByUserId = publishedByUserId; }
    public Instant getPublishedAtUtc() { return publishedAtUtc; }
    public void setPublishedAtUtc(Instant publishedAtUtc) { this.publishedAtUtc = publishedAtUtc; }
    public Instant getExpiresAtUtc() { return expiresAtUtc; }
    public void setExpiresAtUtc(Instant expiresAtUtc) { this.expiresAtUtc = expiresAtUtc; }
    public boolean isPublished() { return isPublished; }
    public void setPublished(boolean published) { isPublished = published; }
}
