package com.hrm.api.holidays.repository;

import com.hrm.api.holidays.domain.Holiday;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HolidayRepository extends JpaRepository<Holiday, UUID> {
    Optional<Holiday> findByIdAndTenantId(UUID id, UUID tenantId);
    List<Holiday> findByTenantIdAndHolidayCalendarIdOrderByHolidayDateAsc(UUID tenantId, UUID holidayCalendarId);
    List<Holiday> findByTenantIdAndHolidayCalendarIdInOrderByHolidayDateAsc(UUID tenantId, Collection<UUID> calendarIds);

    List<Holiday> findByTenantIdAndIdIn(UUID tenantId, Collection<UUID> ids);

    boolean existsByTenantIdAndHolidayCalendarIdAndHolidayDate(UUID tenantId, UUID holidayCalendarId, java.time.LocalDate holidayDate);
}
