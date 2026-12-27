package com.hrm.api.organization.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

public final class OrganizationDtos {

    private OrganizationDtos() {}

    public record StateDto(UUID id, String code, String name, String country) {}
    public record CreateStateRequest(@NotBlank @Size(max = 16) String code, @NotBlank @Size(max = 120) String name, @Size(max = 80) String country) {}

    public record BranchDto(
        UUID id,
        String branchCode,
        String name,
        String address,
        String city,
        UUID stateId,
        String stateName,
        String postalCode,
        String phone,
        boolean isHeadquarters,
        boolean isActive,
        long employeeCount
    ) {}

    public record SaveBranchRequest(
        @NotBlank @Size(max = 32) String branchCode,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 400) String address,
        @NotBlank @Size(max = 100) String city,
        @NotNull UUID stateId,
        @Size(max = 24) String postalCode,
        @Size(max = 32) String phone,
        boolean isHeadquarters,
        boolean isActive
    ) {}

    public record DepartmentDto(
        UUID id,
        String code,
        String name,
        String description,
        UUID parentDepartmentId,
        UUID headEmployeeId,
        boolean isActive,
        long employeeCount
    ) {}

    public record SaveDepartmentRequest(
        @NotBlank @Size(max = 32) String code,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 400) String description,
        UUID parentDepartmentId,
        UUID headEmployeeId,
        boolean isActive
    ) {}

    public record DesignationDto(
        UUID id,
        String code,
        String title,
        int level,
        String description,
        boolean isActive,
        long employeeCount
    ) {}

    public record SaveDesignationRequest(
        @NotBlank @Size(max = 32) String code,
        @NotBlank @Size(max = 150) String title,
        @Min(1) @Max(50) int level,
        @Size(max = 400) String description,
        boolean isActive
    ) {}

    public record OrgHierarchyNodeDto(
        UUID id,
        UUID branchId,
        String branchName,
        UUID departmentId,
        String departmentName,
        UUID parentNodeId,
        UUID managerEmployeeId,
        LocalDate effectiveFrom,
        LocalDate effectiveTo
    ) {}

    public record CreateOrgHierarchyNodeRequest(
        @NotNull UUID branchId,
        @NotNull UUID departmentId,
        UUID parentNodeId,
        UUID managerEmployeeId,
        @NotNull LocalDate effectiveFrom
    ) {}

    /** Module API view of a branch for other features. */
    public record BranchSummary(UUID id, String branchCode, String name, UUID stateId, boolean isActive) {}
}
