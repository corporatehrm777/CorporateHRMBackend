package com.hrm.api.payroll.dto;

import com.hrm.api.payroll.domain.PayrollEnums;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class PayrollDtos {

    private PayrollDtos() {}

    public static final String CODE_PATTERN = "^[A-Za-z0-9_-]+$";

    public record PayrollSettingsDto(
        String currencyCode,
        PayrollEnums.PayDayBasis payDayBasis,
        int fixedDaysPerMonth,
        BigDecimal halfDayLopFraction,
        boolean exceptionDaysPayable,
        boolean unrecordedDaysPayable
    ) {}

    public record UpdatePayrollSettingsRequest(
        @NotBlank @Pattern(regexp = "^[A-Za-z]{3}$", message = "must be an ISO 4217 currency code") String currencyCode,
        @NotNull PayrollEnums.PayDayBasis payDayBasis,
        @Min(1) @Max(31) int fixedDaysPerMonth,
        @NotNull @DecimalMin("0") @DecimalMax("1") BigDecimal halfDayLopFraction,
        boolean exceptionDaysPayable,
        boolean unrecordedDaysPayable
    ) {}

    public record SalaryComponentDto(
        UUID id,
        String code,
        String name,
        PayrollEnums.SalaryComponentType componentType,
        PayrollEnums.ComponentCalculation calculation,
        BigDecimal calculationValue,
        String baseComponentCode,
        boolean isProrated,
        int sortOrder
    ) {}

    public record SalaryStructureDto(
        UUID id,
        String code,
        String name,
        String description,
        boolean isActive,
        List<SalaryComponentDto> components
    ) {}

    public record SaveSalaryComponentRequest(
        @NotBlank @Size(max = 32) @Pattern(regexp = CODE_PATTERN) String code,
        @NotBlank @Size(max = 120) String name,
        @NotNull PayrollEnums.SalaryComponentType componentType,
        @NotNull PayrollEnums.ComponentCalculation calculation,
        @NotNull @DecimalMin("0") @DecimalMax("100000000") BigDecimal calculationValue,
        @Size(max = 32) String baseComponentCode,
        boolean isProrated
    ) {}

    /** Components are replaced as a whole and evaluated in the submitted order. */
    public record SaveSalaryStructureRequest(
        @NotBlank @Size(max = 32) @Pattern(regexp = CODE_PATTERN) String code,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 400) String description,
        boolean isActive,
        @NotEmpty @Size(max = 50) List<@Valid SaveSalaryComponentRequest> components
    ) {}

    public record EmployeeSalaryDto(
        UUID id,
        UUID employeeId,
        String employeeCode,
        String employeeName,
        UUID salaryStructureId,
        String salaryStructureName,
        BigDecimal annualCtc,
        BigDecimal monthlyCtc,
        LocalDate effectiveFrom,
        String notes
    ) {}

    public record SaveEmployeeSalaryRequest(
        @NotNull UUID employeeId,
        @NotNull UUID salaryStructureId,
        @NotNull @DecimalMin("0") @DecimalMax("1000000000000") BigDecimal annualCtc,
        @NotNull LocalDate effectiveFrom,
        @Size(max = 400) String notes
    ) {}

    public record PayrollRunDto(
        UUID id,
        int year,
        int month,
        LocalDate periodStart,
        LocalDate periodEnd,
        PayrollEnums.PayrollRunStatus status,
        int employeeCount,
        BigDecimal totalGross,
        BigDecimal totalDeductions,
        BigDecimal totalNet,
        String currencyCode,
        Instant calculatedAtUtc,
        String approvedByName,
        Instant approvedAtUtc,
        Instant disbursedAtUtc,
        String paymentReference,
        String notes
    ) {}

    public record CreatePayrollRunRequest(
        @Min(2000) @Max(2100) int year,
        @Min(1) @Max(12) int month,
        @Size(max = 500) String notes
    ) {}

    public record DisbursePayrollRunRequest(@NotBlank @Size(max = 120) String paymentReference) {}

    public record PayslipSummaryDto(
        UUID id,
        UUID payrollRunId,
        int year,
        int month,
        UUID employeeId,
        String employeeCode,
        String employeeName,
        String departmentName,
        BigDecimal payableDays,
        BigDecimal lopDays,
        BigDecimal grossAmount,
        BigDecimal deductionsAmount,
        BigDecimal netAmount,
        boolean hasWarnings
    ) {}

    public record PayslipLineDto(String componentCode, String componentName, PayrollEnums.SalaryComponentType componentType, BigDecimal amount) {}

    public record PayslipDto(
        UUID id,
        UUID payrollRunId,
        int year,
        int month,
        PayrollEnums.PayrollRunStatus runStatus,
        String currencyCode,
        UUID employeeId,
        String employeeCode,
        String employeeName,
        String departmentName,
        String designationName,
        String salaryStructureName,
        BigDecimal monthlyCtc,
        BigDecimal periodDays,
        BigDecimal payableDays,
        BigDecimal lopDays,
        BigDecimal grossAmount,
        BigDecimal deductionsAmount,
        BigDecimal netAmount,
        List<String> warnings,
        List<PayslipLineDto> lines
    ) {}
}
