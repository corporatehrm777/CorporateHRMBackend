package com.hrm.api.payroll.domain;

public final class PayrollEnums {

    private PayrollEnums() {}

    public enum SalaryComponentType { Earning, Deduction }

    /**
     * How a component's monthly amount is derived. {@code Fixed}: the configured amount.
     * {@code PercentOfCtc}: percent of monthly CTC. {@code PercentOfComponent}: percent of an earlier
     * component (e.g. a deduction on basic pay). {@code Remainder}: monthly CTC minus earlier earnings.
     */
    public enum ComponentCalculation { Fixed, PercentOfCtc, PercentOfComponent, Remainder }

    public enum PayrollRunStatus { Draft, Calculated, Approved, Disbursed }

    /** Denominator of pro-ration: the month's calendar days or a company-wide fixed number. */
    public enum PayDayBasis { CalendarDays, FixedDays }
}
