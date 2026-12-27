package com.hrm.api.assets.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "assets",
    uniqueConstraints = @UniqueConstraint(name = "ux_assets_tag", columnNames = {"tenant_id", "asset_tag"}),
    indexes = @Index(name = "ix_assets_status", columnList = "tenant_id, status"))
public class Asset extends TenantScopedEntity {

    @Column(name = "asset_tag", nullable = false, length = 64)
    private String assetTag = "";

    @Column(name = "name", nullable = false, length = 150)
    private String name = "";

    @Column(name = "asset_category_id", nullable = false)
    private UUID assetCategoryId;

    @Column(name = "serial_number", length = 120)
    private String serialNumber;

    @Column(name = "branch_id")
    private UUID branchId;

    @Column(name = "purchase_date")
    private LocalDate purchaseDate;

    @Column(name = "purchase_cost", precision = 14, scale = 2)
    private BigDecimal purchaseCost;

    @Enumerated(EnumType.STRING)
    @Column(name = "asset_condition", nullable = false, length = 24)
    private AssetEnums.AssetCondition condition = AssetEnums.AssetCondition.New;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 24)
    private AssetEnums.AssetStatus status = AssetEnums.AssetStatus.Available;

    @Column(name = "notes", length = 1000)
    private String notes = "";

    public String getAssetTag() { return assetTag; }
    public void setAssetTag(String assetTag) { this.assetTag = assetTag; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public UUID getAssetCategoryId() { return assetCategoryId; }
    public void setAssetCategoryId(UUID assetCategoryId) { this.assetCategoryId = assetCategoryId; }
    public String getSerialNumber() { return serialNumber; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }
    public UUID getBranchId() { return branchId; }
    public void setBranchId(UUID branchId) { this.branchId = branchId; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public void setPurchaseDate(LocalDate purchaseDate) { this.purchaseDate = purchaseDate; }
    public BigDecimal getPurchaseCost() { return purchaseCost; }
    public void setPurchaseCost(BigDecimal purchaseCost) { this.purchaseCost = purchaseCost; }
    public AssetEnums.AssetCondition getCondition() { return condition; }
    public void setCondition(AssetEnums.AssetCondition condition) { this.condition = condition; }
    public AssetEnums.AssetStatus getStatus() { return status; }
    public void setStatus(AssetEnums.AssetStatus status) { this.status = status; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
