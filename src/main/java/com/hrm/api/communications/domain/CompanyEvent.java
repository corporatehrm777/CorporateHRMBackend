package com.hrm.api.communications.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "company_events", indexes = @Index(name = "ix_company_events_tenant_date", columnList = "tenant_id, event_date"))
public class CompanyEvent extends TenantScopedEntity {

    @Column(name = "title", nullable = false, length = 200)
    private String title = "";

    @Column(name = "description", length = 1500)
    private String description = "";

    @Column(name = "event_date", nullable = false)
    private LocalDate eventDate;

    @Column(name = "branch_id")
    private UUID branchId;

    @Column(name = "location", length = 200)
    private String location = "";

    @Column(name = "category", length = 64)
    private String category = "CompanyEvent";

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDate getEventDate() { return eventDate; }
    public void setEventDate(LocalDate eventDate) { this.eventDate = eventDate; }
    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
}
