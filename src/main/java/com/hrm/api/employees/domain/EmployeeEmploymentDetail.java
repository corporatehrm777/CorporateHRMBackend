package com.hrm.api.employees.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "employee_employment_details", indexes = {
    @Index(name = "ix_emp_employment_tenant_status", columnList = "tenant_id, employment_status"),
    @Index(name = "ix_emp_employment_tenant_joining", columnList = "tenant_id, joining_date"),
    @Index(name = "ix_emp_employment_tenant_exit", columnList = "tenant_id, exit_date")
})
public class EmployeeEmploymentDetail extends TenantScopedEntity {

    @Column(name = "employee_id", nullable = false, unique = true)
    private UUID employeeId;

    @Column(name = "joining_date", nullable = false)
    private LocalDate joiningDate;

    @Column(name = "exit_date")
    private LocalDate exitDate;

    @Column(name = "last_working_day")
    private LocalDate lastWorkingDay;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", nullable = false, length = 32)
    private EmployeeEnums.EmploymentType employmentType = EmployeeEnums.EmploymentType.FullTime;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_status", nullable = false, length = 32)
    private EmployeeEnums.EmploymentStatus employmentStatus = EmployeeEnums.EmploymentStatus.Active;

    @Enumerated(EnumType.STRING)
    @Column(name = "probation_status", nullable = false, length = 32)
    private EmployeeEnums.ProbationStatus probationStatus = EmployeeEnums.ProbationStatus.OnProbation;

    @Column(name = "probation_end_date")
    private LocalDate probationEndDate;

    @Column(name = "resignation_reason", length = 500)
    private String resignationReason;

    @Column(name = "exit_clearance_notes", length = 1000)
    private String exitClearanceNotes;

    @Column(name = "is_exit_cleared", nullable = false)
    private boolean isExitCleared;

    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public LocalDate getJoiningDate() { return joiningDate; }
    public void setJoiningDate(LocalDate joiningDate) { this.joiningDate = joiningDate; }
    public LocalDate getExitDate() { return exitDate; }
    public void setExitDate(LocalDate exitDate) { this.exitDate = exitDate; }
    public LocalDate getLastWorkingDay() { return lastWorkingDay; }
    public void setLastWorkingDay(LocalDate lastWorkingDay) { this.lastWorkingDay = lastWorkingDay; }
    public EmployeeEnums.EmploymentType getEmploymentType() { return employmentType; }
    public void setEmploymentType(EmployeeEnums.EmploymentType employmentType) { this.employmentType = employmentType; }
    public EmployeeEnums.EmploymentStatus getEmploymentStatus() { return employmentStatus; }
    public void setEmploymentStatus(EmployeeEnums.EmploymentStatus employmentStatus) { this.employmentStatus = employmentStatus; }
    public EmployeeEnums.ProbationStatus getProbationStatus() { return probationStatus; }
    public void setProbationStatus(EmployeeEnums.ProbationStatus probationStatus) { this.probationStatus = probationStatus; }
    public LocalDate getProbationEndDate() { return probationEndDate; }
    public void setProbationEndDate(LocalDate probationEndDate) { this.probationEndDate = probationEndDate; }
    public String getResignationReason() { return resignationReason; }
    public void setResignationReason(String resignationReason) { this.resignationReason = resignationReason; }
    public String getExitClearanceNotes() { return exitClearanceNotes; }
    public void setExitClearanceNotes(String exitClearanceNotes) { this.exitClearanceNotes = exitClearanceNotes; }
    public boolean isExitCleared() { return isExitCleared; }
    public void setExitCleared(boolean exitCleared) { isExitCleared = exitCleared; }
}
