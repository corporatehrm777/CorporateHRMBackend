package com.hrm.api.assets.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

/** Custody history: one row per hand-over; {@code returnedOn == null} is the current holder. */
@Entity
@Table(name = "asset_assignments", indexes = {
    @Index(name = "ix_asset_assignments_asset", columnList = "tenant_id, asset_id, assigned_on"),
    @Index(name = "ix_asset_assignments_employee", columnList = "tenant_id, employee_id, returned_on")
})
public class AssetAssignment extends TenantScopedEntity {

    @Column(name = "asset_id", nullable = false)
    private UUID assetId;

    @Column(name = "employee_id", nullable = false)
    private UUID employeeId;

    @Column(name = "assigned_on", nullable = false)
    private LocalDate assignedOn;

    @Column(name = "expected_return_on")
    private LocalDate expectedReturnOn;

    @Column(name = "returned_on")
    private LocalDate returnedOn;

    @Enumerated(EnumType.STRING)
    @Column(name = "condition_on_return", length = 24)
    private AssetEnums.AssetCondition conditionOnReturn;

    @Column(name = "notes", length = 500)
    private String notes = "";

    public UUID getAssetId() { return assetId; }
    public void setAssetId(UUID assetId) { this.assetId = assetId; }
    public UUID getEmployeeId() { return employeeId; }
    public void setEmployeeId(UUID employeeId) { this.employeeId = employeeId; }
    public LocalDate getAssignedOn() { return assignedOn; }
    public void setAssignedOn(LocalDate assignedOn) { this.assignedOn = assignedOn; }
    public LocalDate getExpectedReturnOn() { return expectedReturnOn; }
    public void setExpectedReturnOn(LocalDate expectedReturnOn) { this.expectedReturnOn = expectedReturnOn; }
    public LocalDate getReturnedOn() { return returnedOn; }
    public void setReturnedOn(LocalDate returnedOn) { this.returnedOn = returnedOn; }
    public AssetEnums.AssetCondition getConditionOnReturn() { return conditionOnReturn; }
    public void setConditionOnReturn(AssetEnums.AssetCondition conditionOnReturn) { this.conditionOnReturn = conditionOnReturn; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
