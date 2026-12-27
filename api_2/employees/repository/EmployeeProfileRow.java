package com.hrm.api.employees.repository;

import com.hrm.api.employees.domain.EmployeeEnums;
import java.time.LocalDate;
import java.util.UUID;

/** Flat projection joining employee, personal and employment details (reports, celebrations). */
public record EmployeeProfileRow(
    UUID id,
    String employeeCode,
    String fullName,
    String workEmail,
    UUID branchId,
    UUID departmentId,
    UUID designationId,
    UUID reportingManagerId,
    LocalDate dateOfBirth,
    Boolean showBirthdayToPeers,
    Boolean showAnniversaryToPeers,
    LocalDate joiningDate,
    LocalDate exitDate,
    EmployeeEnums.EmploymentType employmentType,
    EmployeeEnums.EmploymentStatus employmentStatus,
    EmployeeEnums.ProbationStatus probationStatus
) {}
