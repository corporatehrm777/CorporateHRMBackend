package com.hrm.api.assets.dto;

import com.hrm.api.assets.domain.AssetEnums;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public final class AssetDtos {

    private AssetDtos() {}

    public record AssetCategoryDto(UUID id, String code, String name, boolean isActive) {}

    public record SaveAssetCategoryRequest(
        @NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9_-]+$") String code,
        @NotBlank @Size(max = 120) String name,
        boolean isActive
    ) {}

    public record AssetDto(
        UUID id,
        String assetTag,
        String name,
        UUID assetCategoryId,
        String categoryName,
        String serialNumber,
        UUID branchId,
        String branchName,
        LocalDate purchaseDate,
        BigDecimal purchaseCost,
        AssetEnums.AssetCondition condition,
        AssetEnums.AssetStatus status,
        String notes,
        UUID holderEmployeeId,
        String holderName,
        LocalDate assignedOn,
        LocalDate expectedReturnOn
    ) {}

    /** {@code status} accepts Available, UnderRepair, Retired or Lost; Assigned comes from the assign action. */
    public record SaveAssetRequest(
        @NotBlank @Size(max = 64) String assetTag,
        @NotBlank @Size(max = 150) String name,
        @NotNull UUID assetCategoryId,
        @Size(max = 120) String serialNumber,
        UUID branchId,
        LocalDate purchaseDate,
        @DecimalMin("0") @DecimalMax("1000000000000") BigDecimal purchaseCost,
        @NotNull AssetEnums.AssetCondition condition,
        @NotNull AssetEnums.AssetStatus status,
        @Size(max = 1000) String notes
    ) {}

    public record AssignAssetRequest(
        @NotNull UUID employeeId,
        @NotNull LocalDate assignedOn,
        LocalDate expectedReturnOn,
        @Size(max = 500) String notes
    ) {}

    public record ReturnAssetRequest(
        @NotNull LocalDate returnedOn,
        @NotNull AssetEnums.AssetCondition condition,
        @Size(max = 500) String notes
    ) {}

    public record AssetAssignmentDto(
        UUID id,
        UUID assetId,
        UUID employeeId,
        String employeeName,
        LocalDate assignedOn,
        LocalDate expectedReturnOn,
        LocalDate returnedOn,
        AssetEnums.AssetCondition conditionOnReturn,
        String notes
    ) {}
}
