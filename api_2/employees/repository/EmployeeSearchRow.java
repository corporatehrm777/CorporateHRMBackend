package com.hrm.api.employees.repository;

import com.hrm.api.employees.domain.EmployeeEnums;
import java.time.LocalDate;
import java.util.UUID;

/** Flat projection for the directory search (employee + employment detail in one query). */
public record EmployeeSearchRow(
    UUID id,
    String employeeCode,
    String fullName,
    String workEmail,
    String biometricEmployeeCode,
    UUID branchId,
    UUID departmentId,
    UUID designationId,
    UUID reportingManagerId,
    boolean attendanceProcessingEnabled,
    EmployeeEnums.EmploymentType employmentType,
    EmployeeEnums.EmploymentStatus employmentStatus,
    EmployeeEnums.ProbationStatus probationStatus,
    LocalDate joiningDate
) {}
