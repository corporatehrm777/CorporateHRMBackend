package com.hrm.api.recruitment.dto;

import com.hrm.api.employees.domain.EmployeeEnums;
import com.hrm.api.recruitment.domain.RecruitmentEnums;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class RecruitmentDtos {

    private RecruitmentDtos() {}

    public record JobOpeningDto(
        UUID id,
        String code,
        String title,
        UUID departmentId,
        String departmentName,
        UUID designationId,
        String designationName,
        UUID branchId,
        String branchName,
        EmployeeEnums.EmploymentType employmentType,
        int positions,
        long hiredCount,
        String description,
        RecruitmentEnums.OpeningStatus status,
        UUID hiringManagerEmployeeId,
        String hiringManagerName,
        LocalDate targetDate
    ) {}

    public record SaveJobOpeningRequest(
        @NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9_-]+$") String code,
        @NotBlank @Size(max = 150) String title,
        @NotNull UUID departmentId,
        @NotNull UUID designationId,
        @NotNull UUID branchId,
        @NotNull EmployeeEnums.EmploymentType employmentType,
        @Min(1) @Max(1000) int positions,
        @Size(max = 4000) String description,
        @NotNull RecruitmentEnums.OpeningStatus status,
        UUID hiringManagerEmployeeId,
        LocalDate targetDate
    ) {}

    public record CandidateDto(
        UUID id,
        String fullName,
        String email,
        String phone,
        RecruitmentEnums.CandidateSource source,
        String currentCompany,
        BigDecimal experienceYears,
        String resumeFileName,
        String notes
    ) {}

    public record SaveCandidateRequest(
        @NotBlank @Size(max = 200) String fullName,
        @NotBlank @Email @Size(max = 200) String email,
        @Size(max = 32) String phone,
        @NotNull RecruitmentEnums.CandidateSource source,
        @Size(max = 150) String currentCompany,
        @DecimalMin("0") @DecimalMax("80") BigDecimal experienceYears,
        @Size(max = 2000) String notes
    ) {}

    public record JobApplicationDto(
        UUID id,
        UUID jobOpeningId,
        String openingTitle,
        UUID candidateId,
        String candidateName,
        String candidateEmail,
        RecruitmentEnums.ApplicationStage stage,
        LocalDate appliedOn,
        RecruitmentEnums.OfferStatus offerStatus,
        BigDecimal offeredAnnualCtc,
        LocalDate offeredJoiningDate,
        String rejectionReason,
        UUID hiredEmployeeId
    ) {}

    public record CreateJobApplicationRequest(@NotNull UUID jobOpeningId, @NotNull UUID candidateId) {}

    public record MoveApplicationStageRequest(
        @NotNull RecruitmentEnums.ApplicationStage stage,
        @Size(max = 500) String notes
    ) {}

    public record SaveOfferRequest(
        @NotNull RecruitmentEnums.OfferStatus offerStatus,
        @NotNull @DecimalMin("0") @DecimalMax("1000000000000") BigDecimal offeredAnnualCtc,
        @NotNull LocalDate offeredJoiningDate
    ) {}

    public record ApplicationStageChangeDto(
        UUID id,
        RecruitmentEnums.ApplicationStage fromStage,
        RecruitmentEnums.ApplicationStage toStage,
        String changedByName,
        Instant changedAtUtc,
        String notes
    ) {}

    public record InterviewDto(
        UUID id,
        UUID jobApplicationId,
        String candidateName,
        String openingTitle,
        String roundName,
        Instant scheduledAtUtc,
        int durationMinutes,
        RecruitmentEnums.InterviewMode mode,
        String location,
        UUID interviewerEmployeeId,
        String interviewerName,
        RecruitmentEnums.InterviewResult result,
        Integer rating,
        String feedback
    ) {}

    public record ScheduleInterviewRequest(
        @NotNull UUID jobApplicationId,
        @NotBlank @Size(max = 120) String roundName,
        @NotNull Instant scheduledAtUtc,
        @Min(5) @Max(480) int durationMinutes,
        @NotNull RecruitmentEnums.InterviewMode mode,
        @Size(max = 500) String location,
        @NotNull UUID interviewerEmployeeId
    ) {}

    public record InterviewFeedbackRequest(
        @NotNull RecruitmentEnums.InterviewResult result,
        @Min(1) @Max(5) Integer rating,
        @Size(max = 4000) String feedback
    ) {}
}
