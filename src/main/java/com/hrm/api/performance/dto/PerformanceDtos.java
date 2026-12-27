package com.hrm.api.performance.dto;

import com.hrm.api.performance.domain.PerformanceEnums;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class PerformanceDtos {

    private PerformanceDtos() {}

    public record ReviewCycleDto(
        UUID id,
        String name,
        LocalDate periodStart,
        LocalDate periodEnd,
        LocalDate selfReviewDue,
        LocalDate managerReviewDue,
        int ratingScaleMax,
        PerformanceEnums.CycleStatus status,
        long reviewCount,
        long completedCount
    ) {}

    public record SaveReviewCycleRequest(
        @NotBlank @Size(max = 150) String name,
        @NotNull LocalDate periodStart,
        @NotNull LocalDate periodEnd,
        @NotNull LocalDate selfReviewDue,
        @NotNull LocalDate managerReviewDue,
        @Min(2) @Max(10) int ratingScaleMax
    ) {}

    public record GoalDto(
        UUID id,
        UUID employeeId,
        String employeeName,
        UUID reviewCycleId,
        String reviewCycleName,
        String title,
        String description,
        int weightPercent,
        LocalDate targetDate,
        int progressPercent,
        PerformanceEnums.GoalStatus status
    ) {}

    public record SaveGoalRequest(
        @NotNull UUID employeeId,
        UUID reviewCycleId,
        @NotBlank @Size(max = 200) String title,
        @Size(max = 2000) String description,
        @Min(0) @Max(100) int weightPercent,
        LocalDate targetDate,
        @Min(0) @Max(100) int progressPercent,
        @NotNull PerformanceEnums.GoalStatus status
    ) {}

    public record PerformanceReviewDto(
        UUID id,
        UUID reviewCycleId,
        String reviewCycleName,
        int ratingScaleMax,
        UUID employeeId,
        String employeeName,
        UUID reviewerEmployeeId,
        String reviewerName,
        PerformanceEnums.ReviewStatus status,
        Integer selfRating,
        String selfComments,
        Instant selfSubmittedAtUtc,
        Integer managerRating,
        String managerComments,
        Instant managerSubmittedAtUtc
    ) {}

    /** Rating is validated against the cycle's own scale. */
    public record SubmitReviewRequest(@Min(1) @Max(10) int rating, @NotBlank @Size(max = 4000) String comments) {}
}
