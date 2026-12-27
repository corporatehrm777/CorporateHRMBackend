package com.hrm.api.workforce.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class WorkforceDtos {

    private WorkforceDtos() {}

    public record HeadcountPlanDto(
        UUID id,
        int planYear,
        UUID departmentId,
        String departmentName,
        UUID branchId,
        String branchName,
        UUID designationId,
        String designationName,
        int plannedHeadcount,
        BigDecimal budgetAmount,
        String notes
    ) {}

    public record SaveHeadcountPlanRequest(
        @Min(2000) @Max(2100) int planYear,
        @NotNull UUID departmentId,
        UUID branchId,
        UUID designationId,
        @Min(0) @Max(1000000) int plannedHeadcount,
        @DecimalMin("0") @DecimalMax("100000000000000") BigDecimal budgetAmount,
        @Size(max = 1000) String notes
    ) {}

    /** Planned vs. current headcount and open requisitions of one department. */
    public record DepartmentPlanDto(UUID departmentId, String departmentName, long planned, long active, long openPositions, long gap) {}

    public record MonthlyMovementDto(int month, long joiners, long leavers, long headcountAtMonthEnd) {}

    public record DepartmentAttritionDto(UUID departmentId, String departmentName, long leavers, double averageHeadcount, double attritionRatePercent) {}

    public record TenureBucketDto(String label, long employees) {}

    public record WorkforceInsightsDto(
        int year,
        long activeHeadcount,
        long plannedHeadcount,
        long openPositions,
        long joiners,
        long leavers,
        double averageHeadcount,
        double attritionRatePercent,
        List<DepartmentPlanDto> departments,
        List<MonthlyMovementDto> months,
        List<DepartmentAttritionDto> attritionByDepartment,
        List<TenureBucketDto> tenure
    ) {}
}
