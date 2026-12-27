package com.hrm.api.shared.web;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** CSV encoding for every export: RFC 4180 quoting plus OWASP CSV-injection neutralisation. */
public final class Csv {

    private static final Pattern NUMERIC = Pattern.compile("^-?\\d+(\\.\\d+)?$");

    private Csv() {}

    /** Header row followed by data rows, CRLF line endings. */
    public static String write(List<String> header, List<List<String>> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append(line(header));
        rows.forEach(row -> sb.append(line(row)));
        return sb.toString();
    }

    public static String cell(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        boolean formulaLike = "=+-@\t\r".indexOf(value.charAt(0)) >= 0 && !NUMERIC.matcher(value).matches();
        String safe = formulaLike ? "'" + value : value;
        boolean quote = safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r") || !safe.equals(value);
        return quote ? "\"" + safe.replace("\"", "\"\"") + "\"" : safe;
    }

    private static String line(List<String> cells) {
        return cells.stream().map(Csv::cell).collect(Collectors.joining(",")) + "\r\n";
    }
}
