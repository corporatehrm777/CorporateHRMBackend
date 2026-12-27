package com.hrm.api.attendance.repository;

import com.hrm.api.attendance.domain.LateArrivalEscalation;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LateArrivalEscalationRepository extends JpaRepository<LateArrivalEscalation, UUID> {

    List<LateArrivalEscalation> findAllByTenantIdAndYearMonthAndEmployeeIdIn(UUID tenantId, String yearMonth, Collection<UUID> employeeIds);
}
