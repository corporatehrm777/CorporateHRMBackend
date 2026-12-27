package com.hrm.api.analytics.service.report;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Column-ordered tabular report body. */
public record ReportTable(List<String> columns, List<Map<String, String>> rows) {

    public static ReportTable of(List<String> columns) {
        return new ReportTable(columns, new ArrayList<>());
    }

    public ReportTable add(Object... values) {
        Map<String, String> row = new LinkedHashMap<>();
        for (int i = 0; i < columns.size(); i++) {
            Object v = i < values.length ? values[i] : null;
            row.put(columns.get(i), v == null ? "" : v.toString());
        }
        rows.add(row);
        return this;
    }
}
