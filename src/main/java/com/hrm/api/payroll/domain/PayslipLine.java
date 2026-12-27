package com.hrm.api.payroll.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/** One computed earning or deduction on a payslip (component name/type are snapshotted). */
@Entity
@Table(name = "payslip_lines", indexes = @Index(name = "ix_payslip_lines_payslip", columnList = "tenant_id, payslip_id, sort_order"))
public class PayslipLine extends TenantScopedEntity {

    @Column(name = "payslip_id", nullable = false)
    private UUID payslipId;

    @Column(name = "component_code", nullable = false, length = 32)
    private String componentCode = "";

    @Column(name = "component_name", nullable = false, length = 120)
    private String componentName = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "component_type", nullable = false, length = 24)
    private PayrollEnums.SalaryComponentType componentType = PayrollEnums.SalaryComponentType.Earning;

    @Column(name = "amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal amount = BigDecimal.ZERO;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    public UUID getPayslipId() { return payslipId; }
    public void setPayslipId(UUID payslipId) { this.payslipId = payslipId; }
    public String getComponentCode() { return componentCode; }
    public void setComponentCode(String componentCode) { this.componentCode = componentCode; }
    public String getComponentName() { return componentName; }
    public void setComponentName(String componentName) { this.componentName = componentName; }
    public PayrollEnums.SalaryComponentType getComponentType() { return componentType; }
    public void setComponentType(PayrollEnums.SalaryComponentType componentType) { this.componentType = componentType; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
