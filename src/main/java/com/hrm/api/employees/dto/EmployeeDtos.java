package com.hrm.api.employees.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import com.hrm.api.employees.domain.EmployeeEnums;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class EmployeeDtos {
    private EmployeeDtos() {}

    public record EmployeeListItemDto(
        UUID id,
        String employeeCode,
        String fullName,
        String workEmail,
        String biometricEmployeeCode,
        UUID branchId,
        String branchName,
        UUID departmentId,
        String departmentName,
        UUID designationId,
        String designationTitle,
        UUID reportingManagerId,
        String reportingManagerName,
        EmployeeEnums.EmploymentType employmentType,
        EmployeeEnums.EmploymentStatus employmentStatus,
        EmployeeEnums.ProbationStatus probationStatus,
        LocalDate joiningDate,
        boolean attendanceProcessingEnabled
    ) {}

    public record EmployeeDocumentDto(
        UUID id,
        UUID employeeId,
        UUID documentGroupId,
        String title,
        EmployeeEnums.DocumentCategory category,
        String fileName,
        String contentType,
        long sizeBytes,
        int version,
        boolean isCurrent,
        boolean isConfidential,
        String versionNotes,
        UUID uploadedByUserId,
        Instant uploadedAtUtc,
        Instant archivedAtUtc
    ) {}

    public record UpdateDocumentMetadataRequest(
        @NotBlank @Size(max = 200) String title,
        @NotNull EmployeeEnums.DocumentCategory category,
        boolean isConfidential
    ) {}

    public record EmployeeStatusHistoryDto(
        UUID id,
        EmployeeEnums.EmploymentStatus previousStatus,
        EmployeeEnums.EmploymentStatus newStatus,
        UUID previousBranchId,
        UUID newBranchId,
        UUID previousDepartmentId,
        UUID newDepartmentId,
        LocalDate effectiveFrom,
        String reason,
        Instant createdAtUtc
    ) {}

    public record EmployeeReportingHistoryDto(
        UUID id,
        UUID previousManagerId,
        UUID newManagerId,
        LocalDate effectiveFrom,
        String reason,
        Instant createdAtUtc
    ) {}

    public record EmployeeDetailDto(
        UUID id,
        String employeeCode,
        String fullName,
        String workEmail,
        String biometricEmployeeCode,
        UUID branchId,
        String branchName,
        UUID departmentId,
        String departmentName,
        UUID designationId,
        String designationTitle,
        UUID reportingManagerId,
        String reportingManagerName,
        boolean attendanceProcessingEnabled,
        LocalDate dateOfBirth,
        String personalEmail,
        String contactNumber,
        String address,
        String emergencyContactName,
        String emergencyContactPhone,
        String emergencyContactRelation,
        boolean showBirthdayToPeers,
        boolean showAnniversaryToPeers,
        LocalDate joiningDate,
        LocalDate exitDate,
        LocalDate lastWorkingDay,
        EmployeeEnums.EmploymentType employmentType,
        EmployeeEnums.EmploymentStatus employmentStatus,
        EmployeeEnums.ProbationStatus probationStatus,
        LocalDate probationEndDate,
        String resignationReason,
        String exitClearanceNotes,
        boolean isExitCleared,
        List<EmployeeDocumentDto> documents,
        List<EmployeeStatusHistoryDto> statusHistory,
        List<EmployeeReportingHistoryDto> reportingHistory
    ) {}

    /** Personal fields shared by employee creation and profile updates. */
    public interface PersonalDetailInput {
        LocalDate dateOfBirth();
        String personalEmail();
        String contactNumber();
        String address();
        String emergencyContactName();
        String emergencyContactPhone();
        String emergencyContactRelation();
    }

    public record CreateEmployeeRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{1,32}", message = "must be 1-32 letters, digits, '-' or '_'") String employeeCode,
        @NotBlank @Size(max = 200) String fullName,
        @NotBlank @Email @Size(max = 200) String workEmail,
        @Size(max = 64) String biometricEmployeeCode,
        @NotNull UUID branchId,
        @NotNull UUID departmentId,
        @NotNull UUID designationId,
        UUID reportingManagerId,
        boolean attendanceProcessingEnabled,
        @Past LocalDate dateOfBirth,
        @Email @Size(max = 200) String personalEmail,
        @Size(max = 32) String contactNumber,
        @Size(max = 500) String address,
        @Size(max = 150) String emergencyContactName,
        @Size(max = 32) String emergencyContactPhone,
        @Size(max = 60) String emergencyContactRelation,
        LocalDate joiningDate,
        EmployeeEnums.EmploymentType employmentType,
        EmployeeEnums.ProbationStatus probationStatus,
        LocalDate probationEndDate
    ) implements PersonalDetailInput {}

    public record UpdateEmployeeRequest(
        @NotBlank @Size(max = 200) String fullName,
        @NotBlank @Email @Size(max = 200) String workEmail,
        @Size(max = 64) String biometricEmployeeCode,
        boolean attendanceProcessingEnabled,
        @Past LocalDate dateOfBirth,
        @Email @Size(max = 200) String personalEmail,
        @Size(max = 32) String contactNumber,
        @Size(max = 500) String address,
        @Size(max = 150) String emergencyContactName,
        @Size(max = 32) String emergencyContactPhone,
        @Size(max = 60) String emergencyContactRelation,
        boolean showBirthdayToPeers,
        boolean showAnniversaryToPeers,
        EmployeeEnums.EmploymentType employmentType,
        EmployeeEnums.ProbationStatus probationStatus,
        LocalDate probationEndDate
    ) implements PersonalDetailInput {}

    public record TransferEmployeeRequest(
        UUID branchId,
        UUID departmentId,
        UUID designationId,
        UUID reportingManagerId,
        LocalDate effectiveFrom,
        @Size(max = 400) String reason
    ) {}

    public record OnboardEmployeeRequest(
        @NotNull @Valid CreateEmployeeRequest employee,
        UUID individualShiftId,
        LocalDate shiftEffectiveFrom,
        boolean createLoginAccount,
        @Size(max = 256) String initialPassword,
        List<@NotNull UUID> roleIds,
        boolean initializeLeaveBalances
    ) {
        @Override
        public String toString() {
            return "OnboardEmployeeRequest[employee=" + (employee == null ? null : employee.employeeCode()) + "]";
        }
    }

    public record OffboardEmployeeRequest(
        LocalDate resignationOrNoticeDate,
        LocalDate lastWorkingDay,
        EmployeeEnums.EmploymentStatus targetStatus,
        @Size(max = 500) String resignationReason,
        @Size(max = 1000) String exitClearanceNotes,
        boolean isExitCleared,
        boolean disableLoginAccess
    ) {}

    /** Module API: core employee facts other features need (no personal data). */
    public record EmployeeSummary(
        UUID id,
        String employeeCode,
        String fullName,
        String workEmail,
        String biometricEmployeeCode,
        UUID branchId,
        UUID departmentId,
        UUID designationId,
        UUID reportingManagerId,
        boolean attendanceProcessingEnabled
    ) {}

    /** Module API: profile facts for reports and celebrations. */
    public record EmployeeProfileView(
        UUID id,
        String employeeCode,
        String fullName,
        String workEmail,
        UUID branchId,
        UUID departmentId,
        UUID designationId,
        UUID reportingManagerId,
        LocalDate dateOfBirth,
        boolean showBirthdayToPeers,
        boolean showAnniversaryToPeers,
        LocalDate joiningDate,
        LocalDate exitDate,
        EmployeeEnums.EmploymentType employmentType,
        EmployeeEnums.EmploymentStatus employmentStatus,
        EmployeeEnums.ProbationStatus probationStatus
    ) {}

    /** Module API: who the caller may see for a given read-all / read-team permission pair. */
    public record VisibleEmployees(boolean all, java.util.Set<UUID> ids) {
        public boolean canSee(UUID employeeId) {
            return all || (employeeId != null && ids.contains(employeeId));
        }
    }

    public record OnboardingResultDto(
        EmployeeDetailDto employee,
        UUID createdUserId,
        boolean shiftAssigned,
        int leaveBalancesInitialized
    ) {}
}
