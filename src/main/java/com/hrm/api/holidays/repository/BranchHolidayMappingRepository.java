package com.hrm.api.holidays.repository;

import com.hrm.api.holidays.domain.BranchHolidayMapping;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BranchHolidayMappingRepository extends JpaRepository<BranchHolidayMapping, UUID> {

    List<BranchHolidayMapping> findByTenantIdAndHolidayCalendarIdIn(UUID tenantId, Collection<UUID> calendarIds);

    List<BranchHolidayMapping> findByTenantIdAndBranchId(UUID tenantId, UUID branchId);

    @Modifying
    @Query("delete from BranchHolidayMapping m where m.tenantId = :tenantId and m.holidayCalendarId = :calendarId")
    void deleteAllForCalendar(@Param("tenantId") UUID tenantId, @Param("calendarId") UUID calendarId);
}
