package com.hrm.api.payroll.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.UUID;

/** An employee's result for a payroll run, with an organisational snapshot taken at calculation time. */
@Entity
@Table(name = "payslips",
    uniqueConstraints = @UniqueConstraint(name = "ux_payslip_run_employee", columnNames = {"tenant_id", "payroll_run_id", "employee_id"}),
    indexes = @Index(name = "ix_payslips_employee", columnList = "tenant_id, employee_id"))
public class Payslip extends TenantScopedEntity {

    @Column(name = "payroll_run_id", nullable = false)
    private UUID payrollRunId;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "employee_code", nullable = false, length = 40)
    private String employeeCode = "";

    @Column(name = "employee_name", nullable = false, length = 200)
    private String employeeName = "";

    @Column(name = "department_name", length = 150)
    private String departmentName = "";

    @Column(name = "designation_name", length = 150)
    private String designationName = "";

    @Column(name = "salary_structure_name", nullable = false, length = 150)
    private String salaryStructureName = "";

    @Column(name = "monthly_ctc", nullable = false, precision = 14, scale = 2)
    private BigDecimal monthlyCtc = BigDecimal.ZERO;

    @Column(name = "period_days", nullable = false, precision = 5, scale = 2)
    private BigDecimal periodDays = BigDecimal.ZERO;

    @Column(name = "payable_days", nullable = false, precision = 5, scale = 2)
    private BigDecimal payableDays = BigDecimal.ZERO;

    @Column(name = "lop_days", nullable = false, precision = 5, scale = 2)
    private BigDecimal lopDays = BigDecimal.ZERO;

    @Column(name = "gross_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal grossAmount = BigDecimal.ZERO;

    @Column(name = "deductions_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal deductionsAmount = BigDecimal.ZERO;

    @Column(name = "net_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal netAmount = BigDecimal.ZERO;

    /** Human-readable calculation warnings (e.g. days without attendance), newline separated. */
    @Column(name = "warnings", length = 1000)
    private String warnings = "";

    public UUID getPayrollRunId() { return payrollRunId; }
    public void setPayrollRunId(UUID payrollRunId) { this.payrollRunId = payrollRunId; }
    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public String getEmployeeCode() { return employeeCode; }
    public void setEmployeeCode(String employeeCode) { this.employeeCode = employeeCode; }
    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public String getDesignationName() { return designationName; }
    public void setDesignationName(String designationName) { this.designationName = designationName; }
    public String getSalaryStructureName() { return salaryStructureName; }
    public void setSalaryStructureName(String salaryStructureName) { this.salaryStructureName = salaryStructureName; }
    public BigDecimal getMonthlyCtc() { return monthlyCtc; }
    public void setMonthlyCtc(BigDecimal monthlyCtc) { this.monthlyCtc = monthlyCtc; }
    public BigDecimal getPeriodDays() { return periodDays; }
    public void setPeriodDays(BigDecimal periodDays) { this.periodDays = periodDays; }
    public BigDecimal getPayableDays() { return payableDays; }
    public void setPayableDays(BigDecimal payableDays) { this.payableDays = payableDays; }
    public BigDecimal getLopDays() { return lopDays; }
    public void setLopDays(BigDecimal lopDays) { this.lopDays = lopDays; }
    public BigDecimal getGrossAmount() { return grossAmount; }
    public void setGrossAmount(BigDecimal grossAmount) { this.grossAmount = grossAmount; }
    public BigDecimal getDeductionsAmount() { return deductionsAmount; }
    public void setDeductionsAmount(BigDecimal deductionsAmount) { this.deductionsAmount = deductionsAmount; }
    public BigDecimal getNetAmount() { return netAmount; }
    public void setNetAmount(BigDecimal netAmount) { this.netAmount = netAmount; }
    public String getWarnings() { return warnings; }
    public void setWarnings(String warnings) { this.warnings = warnings; }
}
