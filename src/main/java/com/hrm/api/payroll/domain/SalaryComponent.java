package com.hrm.api.payroll.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.util.UUID;

/** One earning or deduction rule of a salary structure; evaluated in {@code sortOrder}. */
@Entity
@Table(name = "salary_components",
    uniqueConstraints = @UniqueConstraint(name = "ux_salary_components_code", columnNames = {"tenant_id", "salary_structure_id", "code"}),
    indexes = @Index(name = "ix_salary_components_structure", columnList = "tenant_id, salary_structure_id, sort_order"))
public class SalaryComponent extends TenantScopedEntity {

    @Column(name = "salary_structure_id", nullable = false)
    private UUID salaryStructureId;

    @Column(name = "code", nullable = false, length = 32)
    private String code = "";

    @Column(name = "name", nullable = false, length = 120)
    private String name = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "component_type", nullable = false, length = 24)
    private PayrollEnums.SalaryComponentType componentType = PayrollEnums.SalaryComponentType.Earning;

    @Enumerated(EnumType.STRING)
    @Column(name = "calculation", nullable = false, length = 32)
    private PayrollEnums.ComponentCalculation calculation = PayrollEnums.ComponentCalculation.Fixed;

    /** Monthly amount for {@code Fixed}; percent for the percentage calculations; unused for {@code Remainder}. */
    @Column(name = "calculation_value", nullable = false, precision = 14, scale = 4)
    private BigDecimal calculationValue = BigDecimal.ZERO;

    @Column(name = "base_component_code", length = 32)
    private String baseComponentCode;

    /** Scaled by payable days / period days (loss of pay) when true. */
    @Column(name = "is_prorated", nullable = false)
    private boolean isProrated = true;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    public UUID getSalaryStructureId() { return salaryStructureId; }
    public void setSalaryStructureId(UUID salaryStructureId) { this.salaryStructureId = salaryStructureId; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public PayrollEnums.SalaryComponentType getComponentType() { return componentType; }
    public void setComponentType(PayrollEnums.SalaryComponentType componentType) { this.componentType = componentType; }
    public PayrollEnums.ComponentCalculation getCalculation() { return calculation; }
    public void setCalculation(PayrollEnums.ComponentCalculation calculation) { this.calculation = calculation; }
    public BigDecimal getCalculationValue() { return calculationValue; }
    public void setCalculationValue(BigDecimal calculationValue) { this.calculationValue = calculationValue; }
    public String getBaseComponentCode() { return baseComponentCode; }
    public void setBaseComponentCode(String baseComponentCode) { this.baseComponentCode = baseComponentCode; }
    public boolean isProrated() { return isProrated; }
    public void setProrated(boolean prorated) { isProrated = prorated; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
