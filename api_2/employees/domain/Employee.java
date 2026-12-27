package com.hrm.api.employees.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import org.hibernate.annotations.SQLRestriction;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;

@Entity
@Table(name = "employees",
    uniqueConstraints = @UniqueConstraint(name = "ux_employees_tenant_code", columnNames = {"tenant_id", "employee_code"}),
    indexes = {
        @Index(name = "ix_employees_tenant_name", columnList = "tenant_id, full_name"),
        @Index(name = "ix_employees_tenant_email", columnList = "tenant_id, work_email"),
        @Index(name = "ix_employees_tenant_branch", columnList = "tenant_id, branch_id"),
        @Index(name = "ix_employees_tenant_department", columnList = "tenant_id, department_id"),
        @Index(name = "ix_employees_tenant_designation", columnList = "tenant_id, designation_id"),
        @Index(name = "ix_employees_tenant_manager", columnList = "tenant_id, reporting_manager_id"),
        @Index(name = "ix_employees_tenant_biometric", columnList = "tenant_id, biometric_employee_code")
    })
@SQLRestriction("is_deleted = false")
public class Employee extends TenantScopedEntity {

    @Column(name = "employee_code", nullable = false, length = 32)
    private String employeeCode = "";

    @Column(name = "full_name", nullable = false, length = 200)
    private String fullName = "";

    @Column(name = "work_email", nullable = false, length = 200)
    private String workEmail = "";

    @Column(name = "biometric_employee_code", length = 64)
    private String biometricEmployeeCode;

    @Column(name = "branch_id", nullable = false)
    private UUID branchId;

    @Column(name = "department_id", nullable = false)
    private UUID departmentId;

    @Column(name = "designation_id", nullable = false)
    private UUID designationId;

    @Column(name = "reporting_manager_id")
    private UUID reportingManagerId;

    @Column(name = "attendance_processing_enabled", nullable = false)
    private boolean attendanceProcessingEnabled = true;

    @Column(name = "is_deleted", nullable = false)
    private boolean isDeleted;

    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getWorkEmail() { return workEmail; }
    public void setWorkEmail(String workEmail) { this.workEmail = workEmail; }
    public String getBiometricEmployeeCode() { return biometricEmployeeCode; }
    public void setBiometricEmployeeCode(String biometricEmployeeCode) { this.biometricEmployeeCode = biometricEmployeeCode; }
    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }
    public UUID getDepartmentId() { return departmentId; }
    public void setDepartmentId(UUID departmentId) { this.departmentId = departmentId; }
    public UUID getDesignationId() { return designationId; }
    public void setDesignationId(UUID designationId) { this.designationId = designationId; }
    public UUID getReportingManagerId() { return reportingManagerId; }
    public void setReportingManagerId(UUID reportingManagerId) { this.reportingManagerId = reportingManagerId; }
    public boolean isAttendanceProcessingEnabled() { return attendanceProcessingEnabled; }
    public void setAttendanceProcessingEnabled(boolean attendanceProcessingEnabled) { this.attendanceProcessingEnabled = attendanceProcessingEnabled; }
    public boolean isDeleted() { return isDeleted; }
    public void setDeleted(boolean deleted) { isDeleted = deleted; }
}
