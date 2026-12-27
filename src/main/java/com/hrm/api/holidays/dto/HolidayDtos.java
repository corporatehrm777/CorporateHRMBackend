package com.hrm.api.holidays.dto;

import com.hrm.api.holidays.domain.HolidayEnums;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class HolidayDtos {

    private HolidayDtos() {}

    public record HolidayDto(
        UUID id,
        UUID holidayCalendarId,
        String name,
        LocalDate holidayDate,
        boolean isOptional,
        String description
    ) {}

    public record HolidayCalendarDto(
        UUID id,
        String name,
        int year,
        HolidayEnums.HolidayScopeType scopeType,
        UUID stateId,
        String stateName,
        boolean isDefault,
        boolean isActive,
        List<UUID> mappedBranchIds,
        List<HolidayDto> holidays
    ) {}

    public record ApplicableHolidayDto(
        UUID holidayId,
        String name,
        LocalDate holidayDate,
        boolean isOptional,
        String calendarName,
        HolidayEnums.HolidayScopeType scopeType,
        boolean selectedByEmployee
    ) {}

    /** Optional-holiday allowance of the caller for a year (PND-010). */
    public record OptionalHolidayAllowanceDto(int year, int maxPerYear, long selected, long remaining) {}

    public record SaveHolidayCalendarRequest(
        @NotBlank @Size(max = 150) String name,
        @Min(2000) @Max(2100) int year,
        @NotNull HolidayEnums.HolidayScopeType scopeType,
        UUID stateId,
        boolean isDefault,
        boolean isActive,
        @Size(max = 500) List<UUID> branchIds
    ) {}

    public record SaveHolidayRequest(
        @NotNull UUID holidayCalendarId,
        @NotBlank @Size(max = 150) String name,
        @NotNull LocalDate holidayDate,
        boolean isOptional,
        @Size(max = 500) String description
    ) {}
}
