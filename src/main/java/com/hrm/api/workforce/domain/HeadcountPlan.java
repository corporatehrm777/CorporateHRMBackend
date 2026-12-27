package com.hrm.api.workforce.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** Planned headcount for a department (optionally narrowed to a branch and designation) in a plan year. */
@Entity
@Table(name = "headcount_plans", indexes = @Index(name = "ix_headcount_plans_year", columnList = "tenant_id, plan_year, department_id"))
public class HeadcountPlan extends TenantScopedEntity {

    @Column(name = "plan_year", nullable = false)
    private int planYear;

    @Column(name = "department_id", nullable = false)
    private UUID departmentId;

    @Column(name = "branch_id")
    private UUID branchId;

    @Column(name = "designation_id")
    private UUID designationId;

    @Column(name = "planned_headcount", nullable = false)
    private int plannedHeadcount;

    @Column(name = "budget_amount", precision = 16, scale = 2)
    private BigDecimal budgetAmount;

    @Column(name = "notes", length = 1000)
    private String notes = "";

    public int getPlanYear() { return planYear; }
    public void setPlanYear(int planYear) { this.planYear = planYear; }
    public UUID getDepartmentId() { return departmentId; }
    public void setDepartmentId(UUID departmentId) { this.departmentId = departmentId; }
    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }
    public UUID getDesignationId() { return designationId; }
    public void setDesignationId(UUID designationId) { this.designationId = designationId; }
    public int getPlannedHeadcount() { return plannedHeadcount; }
    public void setPlannedHeadcount(int plannedHeadcount) { this.plannedHeadcount = plannedHeadcount; }
    public BigDecimal getBudgetAmount() { return budgetAmount; }
    public void setBudgetAmount(BigDecimal budgetAmount) { this.budgetAmount = budgetAmount; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
