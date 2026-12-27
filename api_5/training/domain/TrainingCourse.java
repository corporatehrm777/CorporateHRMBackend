package com.hrm.api.training.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

@Entity
@Table(name = "training_courses", uniqueConstraints = @UniqueConstraint(name = "ux_training_courses_code", columnNames = {"tenant_id", "code"}))
public class TrainingCourse extends TenantScopedEntity {

    @Column(name = "code", nullable = false, length = 32)
    private String code = "";

    @Column(name = "title", nullable = false, length = 200)
    private String title = "";

    @Column(name = "description", length = 4000)
    private String description = "";

    @Column(name = "category", length = 120)
    private String category = "";

    @Column(name = "duration_hours", nullable = false, precision = 6, scale = 2)
    private BigDecimal durationHours = BigDecimal.ZERO;

    @Column(name = "is_mandatory", nullable = false)
    private boolean isMandatory;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public BigDecimal getDurationHours() { return durationHours; }
    public void setDurationHours(BigDecimal durationHours) { this.durationHours = durationHours; }
    public boolean isMandatory() { return isMandatory; }
    public void setMandatory(boolean mandatory) { isMandatory = mandatory; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
}
