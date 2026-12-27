package com.hrm.api.training.dto;

import com.hrm.api.training.domain.TrainingEnums;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class TrainingDtos {

    private TrainingDtos() {}

    public record TrainingCourseDto(
        UUID id, String code, String title, String description, String category, BigDecimal durationHours, boolean isMandatory, boolean isActive
    ) {}

    public record SaveTrainingCourseRequest(
        @NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9_-]+$") String code,
        @NotBlank @Size(max = 200) String title,
        @Size(max = 4000) String description,
        @Size(max = 120) String category,
        @NotNull @DecimalMin("0") @DecimalMax("10000") BigDecimal durationHours,
        boolean isMandatory,
        boolean isActive
    ) {}

    public record TrainingSessionDto(
        UUID id,
        UUID trainingCourseId,
        String courseTitle,
        boolean isMandatory,
        Instant startsAtUtc,
        Instant endsAtUtc,
        String trainer,
        TrainingEnums.DeliveryMode deliveryMode,
        String location,
        int capacity,
        long seatsTaken,
        TrainingEnums.SessionStatus status,
        UUID myEnrollmentId,
        TrainingEnums.EnrollmentStatus myEnrollmentStatus
    ) {}

    public record SaveTrainingSessionRequest(
        @NotNull UUID trainingCourseId,
        @NotNull Instant startsAtUtc,
        @NotNull Instant endsAtUtc,
        @NotBlank @Size(max = 200) String trainer,
        @NotNull TrainingEnums.DeliveryMode deliveryMode,
        @Size(max = 500) String location,
        @Min(1) @Max(10000) int capacity,
        @NotNull TrainingEnums.SessionStatus status
    ) {}

    /** Empty {@code employeeIds} enrolls the caller; administrators may enroll others. */
    public record EnrollRequest(@Size(max = 500) List<@NotNull UUID> employeeIds) {}

    public record TrainingEnrollmentDto(
        UUID id,
        UUID trainingSessionId,
        String courseTitle,
        Instant startsAtUtc,
        UUID employeeId,
        String employeeName,
        TrainingEnums.EnrollmentStatus status,
        BigDecimal score,
        String feedback,
        LocalDate completedOn
    ) {}

    public record UpdateEnrollmentRequest(
        @NotNull TrainingEnums.EnrollmentStatus status,
        @DecimalMin("0") @DecimalMax("100") BigDecimal score,
        @Size(max = 2000) String feedback
    ) {}
}
