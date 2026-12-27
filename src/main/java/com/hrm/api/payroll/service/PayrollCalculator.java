package com.hrm.api.payroll.service;

import com.hrm.api.payroll.domain.PayrollEnums.ComponentCalculation;
import com.hrm.api.payroll.domain.PayrollEnums.SalaryComponentType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure salary-structure evaluation (no I/O). Components run in sort order:
 * <ul>
 *   <li>{@code Fixed}, {@code PercentOfCtc} and {@code Remainder} are monthly entitlements, scaled by
 *       the earned share of the month when the component is pro-rated;</li>
 *   <li>{@code PercentOfComponent} applies to the base component's earned amount (e.g. a deduction on
 *       earned basic pay), so it follows the base's pro-ration automatically.</li>
 * </ul>
 * No statutory rule is built in: every earning and deduction is tenant configuration.
 */
public final class PayrollCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private PayrollCalculator() {}

    public record ComponentRule(
        String code,
        String name,
        SalaryComponentType type,
        ComponentCalculation calculation,
        BigDecimal value,
        String baseComponentCode,
        boolean prorated
    ) {}

    public record Line(String code, String name, SalaryComponentType type, BigDecimal amount, int sortOrder) {}

    public record Outcome(List<Line> lines, BigDecimal gross, BigDecimal deductions, BigDecimal net) {}

    public static Outcome calculate(List<ComponentRule> rules, BigDecimal monthlyCtc, BigDecimal prorationFactor) {
        Map<String, BigDecimal> entitled = new HashMap<>();
        Map<String, BigDecimal> earned = new HashMap<>();
        BigDecimal entitledEarnings = BigDecimal.ZERO;
        BigDecimal gross = BigDecimal.ZERO;
        BigDecimal deductions = BigDecimal.ZERO;
        List<Line> lines = new ArrayList<>();
        int order = 0;
        for (ComponentRule rule : rules) {
            // Full-month entitlement (drives the remainder) and the amount actually earned this period.
            BigDecimal entitlement = switch (rule.calculation()) {
                case Fixed -> rule.value();
                case PercentOfCtc -> percent(monthlyCtc, rule.value());
                case PercentOfComponent -> percent(entitled.getOrDefault(rule.baseComponentCode(), BigDecimal.ZERO), rule.value());
                case Remainder -> monthlyCtc.subtract(entitledEarnings).max(BigDecimal.ZERO);
            };
            BigDecimal amount = rule.calculation() == ComponentCalculation.PercentOfComponent
                ? percent(earned.getOrDefault(rule.baseComponentCode(), BigDecimal.ZERO), rule.value())
                : rule.prorated() ? entitlement.multiply(prorationFactor) : entitlement;
            amount = amount.setScale(2, RoundingMode.HALF_UP);
            if (rule.type() == SalaryComponentType.Earning) {
                entitledEarnings = entitledEarnings.add(entitlement);
                gross = gross.add(amount);
            } else {
                deductions = deductions.add(amount);
            }
            entitled.put(rule.code(), entitlement);
            earned.put(rule.code(), amount);
            lines.add(new Line(rule.code(), rule.name(), rule.type(), amount, order++));
        }
        return new Outcome(List.copyOf(lines), gross, deductions, gross.subtract(deductions));
    }

    private static BigDecimal percent(BigDecimal base, BigDecimal percent) {
        return base.multiply(percent).divide(HUNDRED, 6, RoundingMode.HALF_UP);
    }
}
