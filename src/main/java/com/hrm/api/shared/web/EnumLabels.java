package com.hrm.api.shared.web;

import java.util.Arrays;
import java.util.List;

/** Display labels derived from enum constant names ("LateArrivalReport" -> "Late Arrival Report", "HRManager" -> "HR Manager"). */
public final class EnumLabels {

    private EnumLabels() {}

    public record Option(String value, String label) {}

    public static String humanize(String name) {
        return String.join(" ", name.split("(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])"));
    }

    public static <E extends Enum<E>> List<Option> options(Class<E> type) {
        return Arrays.stream(type.getEnumConstants()).map(e -> new Option(e.name(), humanize(e.name()))).toList();
    }
}
