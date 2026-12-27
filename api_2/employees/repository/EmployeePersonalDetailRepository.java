package com.hrm.api.employees.repository;

import com.hrm.api.employees.domain.EmployeePersonalDetail;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeePersonalDetailRepository extends JpaRepository<EmployeePersonalDetail, UUID> {

    Optional<EmployeePersonalDetail> findByEmployeeId(UUID employeeId);
}
