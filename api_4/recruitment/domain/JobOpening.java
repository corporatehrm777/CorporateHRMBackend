package com.hrm.api.recruitment.domain;

import com.hrm.api.employees.domain.EmployeeEnums;
import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;
import java.util.UUID;

/** A requisition for one or more hires into a department/designation/branch. */
@Entity
@Table(name = "job_openings",
    uniqueConstraints = @UniqueConstraint(name = "ux_job_openings_code", columnNames = {"tenant_id", "code"}),
    indexes = @Index(name = "ix_job_openings_status", columnList = "tenant_id, status"))
public class JobOpening extends TenantScopedEntity {

    @Column(name = "code", nullable = false, length = 32)
    private String code = "";

    @Column(name = "title", nullable = false, length = 150)
    private String title = "";

    @Column(name = "department_id", nullable = false)
    private UUID departmentId;

    @Column(name = "designation_id", nullable = false)
    private UUID designationId;

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", nullable = false, length = 24)
    private EmployeeEnums.EmploymentType employmentType = EmployeeEnums.EmploymentType.FullTime;

    @Column(name = "positions", nullable = false)
    private int positions = 1;

    @Column(name = "description", length = 4000)
    private String description = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private RecruitmentEnums.OpeningStatus status = RecruitmentEnums.OpeningStatus.Draft;

    @Column(name = "hiring_manager_employee_id")
    private UUID hiringManagerEmployeeId;

    @Column(name = "target_date")
    private LocalDate targetDate;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public UUID getDepartmentId() { return departmentId; }
    public void setDepartmentId(UUID departmentId) { this.departmentId = departmentId; }
    public UUID getDesignationId() { return designationId; }
    public void setDesignationId(UUID designationId) { this.designationId = designationId; }
    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }
    public EmployeeEnums.EmploymentType getEmploymentType() { return employmentType; }
    public void setEmploymentType(EmployeeEnums.EmploymentType employmentType) { this.employmentType = employmentType; }
    public int getPositions() { return positions; }
    public void setPositions(int positions) { this.positions = positions; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public RecruitmentEnums.OpeningStatus getStatus() { return status; }
    public void setStatus(RecruitmentEnums.OpeningStatus status) { this.status = status; }
    public UUID getHiringManagerEmployeeId() { return hiringManagerEmployeeId; }
    public void setHiringManagerEmployeeId(UUID hiringManagerEmployeeId) { this.hiringManagerEmployeeId = hiringManagerEmployeeId; }
    public LocalDate getTargetDate() { return targetDate; }
    public void setTargetDate(LocalDate targetDate) { this.targetDate = targetDate; }
}
