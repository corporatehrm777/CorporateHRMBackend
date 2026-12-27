package com.hrm.api.payroll.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

/** Company payroll rules: pro-ration basis and how attendance outcomes translate into loss of pay. */
@Entity
@Table(name = "payroll_settings", uniqueConstraints = @UniqueConstraint(name = "ux_payroll_settings_tenant", columnNames = "tenant_id"))
public class PayrollSettings extends TenantScopedEntity {

    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "pay_day_basis", nullable = false, length = 24)
    private PayrollEnums.PayDayBasis payDayBasis = PayrollEnums.PayDayBasis.CalendarDays;

    @Column(name = "fixed_days_per_month", nullable = false)
    private int fixedDaysPerMonth;

    /** Fraction of a day lost for a half-day attendance status (e.g. 0.5). */
    @Column(name = "half_day_lop_fraction", nullable = false, precision = 4, scale = 2)
    private BigDecimal halfDayLopFraction = BigDecimal.ZERO;

    /** Missing-punch / exception days are paid until regularized when true, otherwise they are loss of pay. */
    @Column(name = "exception_days_payable", nullable = false)
    private boolean exceptionDaysPayable;

    /** Days without an attendance record (attendance-enabled employees) are paid when true. */
    @Column(name = "unrecorded_days_payable", nullable = false)
    private boolean unrecordedDaysPayable;

    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }
    public PayrollEnums.PayDayBasis getPayDayBasis() { return payDayBasis; }
    public void setPayDayBasis(PayrollEnums.PayDayBasis payDayBasis) { this.payDayBasis = payDayBasis; }
    public int getFixedDaysPerMonth() { return fixedDaysPerMonth; }
    public void setFixedDaysPerMonth(int fixedDaysPerMonth) { this.fixedDaysPerMonth = fixedDaysPerMonth; }
    public BigDecimal getHalfDayLopFraction() { return halfDayLopFraction; }
    public void setHalfDayLopFraction(BigDecimal halfDayLopFraction) { this.halfDayLopFraction = halfDayLopFraction; }
    public boolean isExceptionDaysPayable() { return exceptionDaysPayable; }
    public void setExceptionDaysPayable(boolean exceptionDaysPayable) { this.exceptionDaysPayable = exceptionDaysPayable; }
    public boolean isUnrecordedDaysPayable() { return unrecordedDaysPayable; }
    public void setUnrecordedDaysPayable(boolean unrecordedDaysPayable) { this.unrecordedDaysPayable = unrecordedDaysPayable; }
}
