package com.hrm.api.training.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "training_sessions", indexes = @Index(name = "ix_training_sessions_start", columnList = "tenant_id, starts_at_utc"))
public class TrainingSession extends TenantScopedEntity {

    @Column(name = "training_course_id", nullable = false)
    private UUID trainingCourseId;

    @Column(name = "starts_at_utc", nullable = false)
    private Instant startsAtUtc;

    @Column(name = "ends_at_utc", nullable = false)
    private Instant endsAtUtc;

    @Column(name = "trainer", nullable = false, length = 200)
    private String trainer = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_mode", nullable = false, length = 24)
    private TrainingEnums.DeliveryMode deliveryMode = TrainingEnums.DeliveryMode.Classroom;

    @Column(name = "location", length = 500)
    private String location = "";

    @Column(name = "capacity", nullable = false)
    private int capacity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private TrainingEnums.SessionStatus status = TrainingEnums.SessionStatus.Scheduled;

    public UUID getTrainingCourseId() { return trainingCourseId; }
    public void setTrainingCourseId(UUID trainingCourseId) { this.trainingCourseId = trainingCourseId; }
    public Instant getStartsAtUtc() { return startsAtUtc; }
    public void setStartsAtUtc(Instant startsAtUtc) { this.startsAtUtc = startsAtUtc; }
    public Instant getEndsAtUtc() { return endsAtUtc; }
    public void setEndsAtUtc(Instant endsAtUtc) { this.endsAtUtc = endsAtUtc; }
    public String getTrainer() { return trainer; }
    public void setTrainer(String trainer) { this.trainer = trainer; }
    public TrainingEnums.DeliveryMode getDeliveryMode() { return deliveryMode; }
    public void setDeliveryMode(TrainingEnums.DeliveryMode deliveryMode) { this.deliveryMode = deliveryMode; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public TrainingEnums.SessionStatus getStatus() { return status; }
    public void setStatus(TrainingEnums.SessionStatus status) { this.status = status; }
}
