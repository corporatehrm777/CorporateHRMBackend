package com.hrm.api.biometrics.integration;

import tools.jackson.core.JsonPointer;
import tools.jackson.databind.JsonNode;
import com.hrm.api.attendance.domain.AttendanceEnums.PunchEventType;
import com.hrm.api.biometrics.domain.PunchFieldMapping;
import com.hrm.api.biometrics.dto.BiometricDtos.ExternalBiometricPunchPayload;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Turns a vendor JSON document into punches using the configured {@link PunchFieldMapping}
 * (SRS 7.2 steps 4 and 6). Records that cannot be read are counted as rejected, never guessed.
 */
@Component
public class PunchPayloadParser {

    public record ParseResult(List<ExternalBiometricPunchPayload> punches, int rejected) {}

    public ParseResult parse(JsonNode root, PunchFieldMapping mapping, ZoneId deviceZone) {
        JsonNode records = mapping.recordsPointer() == null || mapping.recordsPointer().isBlank()
            ? root : root.at(JsonPointer.compile(mapping.recordsPointer()));
        if (records == null || !records.isArray()) {
            throw new IllegalArgumentException("Vendor response does not contain a punch array at '" + mapping.recordsPointer() + "'.");
        }
        Map<String, PunchEventType> events = mapping.eventTypeValues().entrySet().stream()
            .collect(Collectors.toMap(e -> e.getKey().trim().toLowerCase(Locale.ROOT), Map.Entry::getValue, (a, b) -> a));
        DateTimeFormatter pattern = mapping.timestampPattern() == null || mapping.timestampPattern().isBlank()
            ? null : DateTimeFormatter.ofPattern(mapping.timestampPattern());
        List<ExternalBiometricPunchPayload> out = new ArrayList<>();
        int rejected = 0;
        for (JsonNode record : records) {
            String code = text(record, mapping.employeeCodeField());
            Instant timestamp = timestamp(record.at(pointer(mapping.timestampField())), mapping, pattern, deviceZone);
            String rawEvent = text(record, mapping.eventTypeField());
            PunchEventType event = rawEvent == null ? null : events.get(rawEvent.trim().toLowerCase(Locale.ROOT));
            if (code == null || code.isBlank() || timestamp == null || event == null) {
                rejected++;
                continue;
            }
            String device = mapping.deviceCodeField() == null || mapping.deviceCodeField().isBlank() ? null : text(record, mapping.deviceCodeField());
            out.add(new ExternalBiometricPunchPayload(code.trim(), timestamp, event, device));
        }
        return new ParseResult(out, rejected);
    }

    private static Instant timestamp(JsonNode node, PunchFieldMapping mapping, DateTimeFormatter pattern, ZoneId zone) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        try {
            return switch (mapping.timestampFormat()) {
                case IsoInstant -> Instant.parse(node.asText());
                case IsoLocalDateTime -> LocalDateTime.parse(node.asText()).atZone(zone).toInstant();
                case EpochSeconds -> node.canConvertToLong() ? Instant.ofEpochSecond(node.asLong()) : Instant.ofEpochSecond(Long.parseLong(node.asText()));
                case EpochMillis -> node.canConvertToLong() ? Instant.ofEpochMilli(node.asLong()) : Instant.ofEpochMilli(Long.parseLong(node.asText()));
                case Pattern -> pattern == null ? null : LocalDateTime.parse(node.asText(), pattern).atZone(zone).toInstant();
            };
        } catch (DateTimeParseException | NumberFormatException ex) {
            return null;
        }
    }

    private static String text(JsonNode record, String field) {
        JsonNode node = record.at(pointer(field));
        return node == null || node.isMissingNode() || node.isNull() ? null : node.asText();
    }

    private static JsonPointer pointer(String field) {
        return JsonPointer.compile(field.startsWith("/") ? field : "/" + field);
    }
}
