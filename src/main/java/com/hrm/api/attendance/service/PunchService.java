package com.hrm.api.attendance.service;

import com.hrm.api.attendance.domain.AttendanceEnums;
import com.hrm.api.attendance.domain.RawPunchLog;
import com.hrm.api.attendance.dto.AttendanceDtos.IngestionResult;
import com.hrm.api.attendance.dto.AttendanceDtos.RemapOutcome;
import com.hrm.api.attendance.dto.AttendanceDtos.UnmappedCodeSummary;
import com.hrm.api.attendance.dto.AttendanceDtos.PunchInput;
import com.hrm.api.attendance.dto.AttendanceDtos.RawPunchLogDto;
import com.hrm.api.attendance.dto.AttendanceDtos.SubmitPunchRequest;
import com.hrm.api.attendance.event.PunchesIngestedEvent;
import com.hrm.api.attendance.repository.RawPunchLogRepository;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeSummary;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.PermissionsCatalog;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Append-only raw punch capture (web punches and device batches) with SHA-256 de-duplication.
 * Employees can only punch for themselves at server time; back-office entry needs attendance.correct.
 */
@Service
public class PunchService {

    private final RawPunchLogRepository rawPunchRepository;
    private final EmployeeDirectory employees;
    private final ApplicationEventPublisher events;
    private final AuditService auditService;
    private final TenantClock clock;
    private final java.time.Duration futurePunchTolerance;
    private final AttendanceBatcher batcher;
    private final int unmappedPunchBatchLimit;

    public PunchService(RawPunchLogRepository rawPunchRepository, EmployeeDirectory employees, ApplicationEventPublisher events,
                        AuditService auditService, TenantClock clock, com.hrm.api.shared.config.HrmProperties properties,
                        AttendanceBatcher batcher) {
        this.rawPunchRepository = rawPunchRepository;
        this.employees = employees;
        this.events = events;
        this.auditService = auditService;
        this.clock = clock;
        this.futurePunchTolerance = properties.biometrics().futurePunchTolerance();
        this.batcher = batcher;
        this.unmappedPunchBatchLimit = properties.limits().unmappedPunchBatchLimit();
    }

    /** Codes on punches that match no employee yet, newest first (ATT-INT-006, SRS 7.3). */
    @Transactional(readOnly = true)
    public List<UnmappedCodeSummary> unmappedCodes(UUID tenantId) {
        return rawPunchRepository.summarizeUnmapped(tenantId, PageRequest.of(0, unmappedPunchBatchLimit)).stream()
            .map(r -> new UnmappedCodeSummary(r.getCode(), r.getTotal(), r.getFirstSeen(), r.getLastSeen())).toList();
    }

    /**
     * Links unmapped raw punches to employees whose biometric code now matches (after HR fixed the
     * mapping) and recalculates the affected days. The punch data itself is untouched (BR-008).
     */
    @Transactional
    public RemapOutcome remapUnmapped(UUID tenantId) {
        List<RawPunchLog> unmapped = rawPunchRepository.findByTenantIdAndEmployeeIdIsNullOrderByPunchTimestampUtcAsc(
            tenantId, PageRequest.of(0, unmappedPunchBatchLimit));
        if (unmapped.isEmpty()) {
            return new RemapOutcome(0, 0);
        }
        Map<String, EmployeeSummary> mapped = new HashMap<>();
        List<String> codes = unmapped.stream().map(p -> p.getBiometricEmployeeCode() == null ? "" : p.getBiometricEmployeeCode().trim())
            .distinct().toList();
        for (List<String> chunk : batcher.chunks(new ArrayList<>(codes))) {
            mapped.putAll(employees.byBiometricCodes(tenantId, chunk));
        }
        ZoneId zone = clock.zone(tenantId);
        Map<UUID, LocalDate[]> ranges = new HashMap<>();
        int linked = 0;
        for (RawPunchLog p : unmapped) {
            EmployeeSummary e = mapped.get((p.getBiometricEmployeeCode() == null ? "" : p.getBiometricEmployeeCode().trim()).toUpperCase(Locale.ROOT));
            if (e == null) {
                continue;
            }
            p.setEmployeeId(e.id());
            linked++;
            LocalDate day = LocalDate.ofInstant(p.getPunchTimestampUtc(), zone);
            ranges.merge(e.id(), new LocalDate[] {day, day},
                (a, b) -> new LocalDate[] {a[0].isBefore(b[0]) ? a[0] : b[0], a[1].isAfter(b[1]) ? a[1] : b[1]});
        }
        ranges.forEach((employeeId, range) -> events.publishEvent(new PunchesIngestedEvent(tenantId, range[0], range[1], employeeId)));
        if (linked > 0) {
            auditService.record(tenantId, "RawPunchLog", tenantId, "RemapUnmapped", null, Map.of("linked", linked));
        }
        return new RemapOutcome(linked, unmapped.size() - linked);
    }

    @Transactional
    public Result<RawPunchLogDto> recordPunch(SubmitPunchRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        UUID me = CurrentUser.getEmployeeIdOrNull();
        boolean backOffice = CurrentUser.hasPermission(PermissionsCatalog.Attendance.CORRECT);
        boolean forSomeoneElse = (req.employeeId() != null && !req.employeeId().equals(me))
            || (req.employeeId() == null && req.biometricEmployeeCode() != null && !req.biometricEmployeeCode().isBlank());
        if (forSomeoneElse && !backOffice) {
            return Result.failure(DomainError.forbidden("ATT-010", "You can only record your own attendance."));
        }

        EmployeeSummary employee;
        if (forSomeoneElse) {
            employee = req.employeeId() != null
                ? employees.find(tenantId, req.employeeId()).orElse(null)
                : employees.byBiometricCodes(tenantId, List.of(req.biometricEmployeeCode().trim()))
                    .get(req.biometricEmployeeCode().trim().toUpperCase(Locale.ROOT));
        } else {
            employee = employees.find(tenantId, me).orElse(null);
        }
        if (employee == null) {
            return Result.failure(DomainError.notFound("ATT-011", "Employee profile not found for this punch."));
        }
        Instant timestamp = backOffice && req.punchTimestampUtc() != null ? req.punchTimestampUtc() : clock.now();
        String code = employee.biometricEmployeeCode() != null ? employee.biometricEmployeeCode() : employee.employeeCode();
        String hash = computeDeduplicationHash(tenantId, code, timestamp, req.eventType());
        if (rawPunchRepository.existsByTenantIdAndDeduplicationHash(tenantId, hash)) {
            return Result.failure(DomainError.conflict("ATT-001", "Duplicate punch event already recorded."));
        }
        RawPunchLog log = newPunch(tenantId, employee, code, timestamp, req.eventType(),
            req.source() != null && !req.source().isBlank() ? req.source().trim() : "WebPortal", hash, clock.zone(tenantId), null, null);
        rawPunchRepository.save(log);
        if (forSomeoneElse || req.punchTimestampUtc() != null && backOffice) {
            auditService.record(tenantId, "RawPunchLog", log.getId(), "BackOfficePunch", null,
                Map.of("employeeId", employee.id(), "timestamp", timestamp.toString()));
        }
        LocalDate day = LocalDate.ofInstant(timestamp, clock.zone(tenantId));
        events.publishEvent(new PunchesIngestedEvent(tenantId, day, day, employee.id()));
        return Result.success(AttendanceMapper.toPunchDto(log, employee.fullName()));
    }

    /** Module API for device integrations: batch de-duplication and employee mapping in a few queries. */
    @Transactional
    public IngestionResult ingest(UUID tenantId, UUID machineId, UUID syncLogId, List<PunchInput> punches, String source) {
        ZoneId zone = clock.zone(tenantId);
        Map<String, PunchInput> byHash = new LinkedHashMap<>();
        Instant latestAccepted = clock.now().plus(futurePunchTolerance);
        int rejected = 0;
        for (PunchInput p : punches) {
            // ATT-004 / SRS 7.3: incomplete or future-dated records are rejected, never guessed.
            if (p.punchTimestampUtc() == null || p.eventType() == null || p.punchTimestampUtc().isAfter(latestAccepted)) {
                rejected++;
                continue;
            }
            String code = p.biometricEmployeeCode() == null ? "" : p.biometricEmployeeCode().trim();
            byHash.putIfAbsent(computeDeduplicationHash(tenantId, code, p.punchTimestampUtc(), p.eventType()), p);
        }
        Set<String> existing = new HashSet<>();
        List<String> hashes = new ArrayList<>(byHash.keySet());
        for (List<String> chunk : batcher.chunks(hashes)) {
            existing.addAll(rawPunchRepository.findExistingHashes(tenantId, chunk));
        }
        Set<String> codes = new HashSet<>();
        byHash.values().forEach(p -> codes.add(p.biometricEmployeeCode() == null ? "" : p.biometricEmployeeCode().trim()));
        Map<String, EmployeeSummary> mapped = new HashMap<>();
        for (List<String> chunk : batcher.chunks(new ArrayList<>(codes))) {
            mapped.putAll(employees.byBiometricCodes(tenantId, chunk));
        }

        int inserted = 0;
        int unmapped = 0;
        LocalDate minDay = null;
        LocalDate maxDay = null;
        List<RawPunchLog> batch = new ArrayList<>();
        for (Map.Entry<String, PunchInput> entry : byHash.entrySet()) {
            if (existing.contains(entry.getKey())) {
                continue;
            }
            PunchInput p = entry.getValue();
            String code = p.biometricEmployeeCode() == null ? "" : p.biometricEmployeeCode().trim();
            EmployeeSummary employee = mapped.get(code.toUpperCase(Locale.ROOT));
            batch.add(newPunch(tenantId, employee, code, p.punchTimestampUtc(), p.eventType(), source, entry.getKey(), zone, machineId, syncLogId));
            inserted++;
            if (employee == null) {
                unmapped++;
            }
            LocalDate day = LocalDate.ofInstant(p.punchTimestampUtc(), zone);
            minDay = minDay == null || day.isBefore(minDay) ? day : minDay;
            maxDay = maxDay == null || day.isAfter(maxDay) ? day : maxDay;
        }
        rawPunchRepository.saveAll(batch);
        if (inserted > 0) {
            events.publishEvent(new PunchesIngestedEvent(tenantId, minDay, maxDay, null));
        }
        return new IngestionResult(punches.size(), inserted, punches.size() - rejected - inserted, unmapped, rejected);
    }

    public static String computeDeduplicationHash(UUID tenantId, String biometricCode, Instant timestampUtc, AttendanceEnums.PunchEventType eventType) {
        String raw = tenantId + "|" + biometricCode.trim().toUpperCase(Locale.ROOT) + "|" + timestampUtc.getEpochSecond() + "|" + eventType.name();
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable for punch de-duplication.", ex);
        }
    }

    private static RawPunchLog newPunch(UUID tenantId, EmployeeSummary employee, String code, Instant timestamp,
                                        AttendanceEnums.PunchEventType eventType, String source, String hash, ZoneId zone,
                                        UUID machineId, UUID syncLogId) {
        RawPunchLog log = new RawPunchLog();
        log.setTenantId(tenantId);
        log.setEmployeeId(employee != null ? employee.id() : null);
        log.setBiometricEmployeeCode(code);
        log.setBiometricMachineId(machineId);
        log.setBatchSyncLogId(syncLogId);
        log.setPunchTimestampUtc(timestamp);
        log.setPunchLocalTime(LocalDateTime.ofInstant(timestamp, zone));
        log.setEventType(eventType);
        log.setSource(source);
        log.setDeduplicationHash(hash);
        log.setValidSequence(employee != null);
        log.setValidationMessage(employee == null ? "Unmapped biometric employee code" : null);
        return log;
    }
}
