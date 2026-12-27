package com.hrm.api.employees.repository;

import com.hrm.api.employees.domain.EmployeeEmploymentDetail;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmployeeEmploymentDetailRepository extends JpaRepository<EmployeeEmploymentDetail, UUID> {

    Optional<EmployeeEmploymentDetail> findByEmployeeId(UUID employeeId);
}
