package com.hrm.api.holidays.repository;

import com.hrm.api.holidays.domain.HolidayCalendar;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HolidayCalendarRepository extends JpaRepository<HolidayCalendar, UUID> {
    Optional<HolidayCalendar> findByIdAndTenantId(UUID id, UUID tenantId);
    List<HolidayCalendar> findByTenantIdOrderByYearDescNameAsc(UUID tenantId);
    List<HolidayCalendar> findByTenantIdAndYearOrderByNameAsc(UUID tenantId, int year);
    List<HolidayCalendar> findByTenantIdAndYearAndIsActiveTrue(UUID tenantId, int year);
}
