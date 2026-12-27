package com.hrm.api.holidays.repository;

import com.hrm.api.holidays.domain.EmployeeHolidayAssignment;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmployeeHolidayAssignmentRepository extends JpaRepository<EmployeeHolidayAssignment, UUID> {

    List<EmployeeHolidayAssignment> findByTenantIdAndEmployeeId(UUID tenantId, UUID employeeId);

    List<EmployeeHolidayAssignment> findByTenantIdAndEmployeeIdIn(UUID tenantId, Collection<UUID> employeeIds);

    Optional<EmployeeHolidayAssignment> findByTenantIdAndEmployeeIdAndHolidayId(UUID tenantId, UUID employeeId, UUID holidayId);


    @Modifying
    @Query("delete from EmployeeHolidayAssignment a where a.tenantId = :tenantId and a.holidayId = :holidayId")
    void deleteAllForHoliday(@Param("tenantId") UUID tenantId, @Param("holidayId") UUID holidayId);
}
