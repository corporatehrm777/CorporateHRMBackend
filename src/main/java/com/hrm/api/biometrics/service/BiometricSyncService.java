package com.hrm.api.biometrics.service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.hrm.api.attendance.dto.AttendanceDtos.IngestionResult;
import com.hrm.api.attendance.dto.AttendanceDtos.PunchInput;
import com.hrm.api.attendance.service.PunchService;
import com.hrm.api.biometrics.domain.BiometricApiConfiguration;
import com.hrm.api.biometrics.domain.BiometricEnums.BiometricProviderType;
import com.hrm.api.biometrics.domain.BiometricEnums.SyncLogStatus;
import com.hrm.api.biometrics.domain.BiometricEnums.SyncTriggerMode;
import com.hrm.api.biometrics.domain.BiometricMachine;
import com.hrm.api.biometrics.domain.BiometricSyncLog;
import com.hrm.api.biometrics.dto.BiometricDtos.BiometricSyncLogDto;
import com.hrm.api.biometrics.dto.BiometricDtos.ExternalBiometricPunchPayload;
import com.hrm.api.biometrics.dto.BiometricDtos.ImportBiometricBatchRequest;
import com.hrm.api.biometrics.dto.BiometricDtos.TriggerBiometricSyncRequest;
import com.hrm.api.biometrics.integration.BiometricProviderAdapter;
import com.hrm.api.biometrics.integration.BiometricProviderRegistry;
import com.hrm.api.biometrics.integration.PunchPayloadParser;
import com.hrm.api.biometrics.integration.StandardPunchContract;
import com.hrm.api.biometrics.repository.BiometricApiConfigurationRepository;
import com.hrm.api.biometrics.repository.BiometricMachineRepository;
import com.hrm.api.biometrics.repository.BiometricSyncLogRepository;
import com.hrm.api.communications.domain.CommunicationEnums.NotificationEventType;
import com.hrm.api.communications.service.NotificationService;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.persistence.IdCount;
import com.hrm.api.shared.security.CredentialProtector;
import com.hrm.api.shared.security.PermissionsCatalog;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.tenancy.TenantScopeRunner;
import com.hrm.api.shared.time.TenantClock;
import com.hrm.api.tenants.service.TenantQueryService;
import com.hrm.api.tenants.service.TenantUsageProvider;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Biometric synchronisation (SRS 7.2, 7.3): scheduled and manual pulls, retries of failed runs,
 * administrator imports and signed device pushes. Vendor HTTP calls never run inside a database
 * transaction: the sync log is committed first, the vendor is called, then punches are ingested in
 * a new transaction, so a slow vendor cannot hold connections or roll back the audit trail.
 */
@Service
public class BiometricSyncService implements TenantUsageProvider {

    private static final Logger log = LoggerFactory.getLogger(BiometricSyncService.class);

    private final BiometricApiConfigurationRepository configRepository;
    private final BiometricMachineRepository machineRepository;
    private final BiometricSyncLogRepository syncLogRepository;
    private final BiometricProviderRegistry providers;
    private final BiometricConfigService configs;
    private final PunchPayloadParser parser;
    private final DeviceSignatureVerifier signatures;
    private final CredentialProtector credentialProtector;
    private final PunchService punches;
    private final NotificationService notifications;
    private final TenantQueryService tenants;
    private final TenantScopeRunner tenantScope;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate tx;
    private final TenantClock clock;
    private final HrmProperties.Biometrics settings;
    private final HrmProperties.Limits limits;

    public BiometricSyncService(
        BiometricApiConfigurationRepository configRepository,
        BiometricMachineRepository machineRepository,
        BiometricSyncLogRepository syncLogRepository,
        BiometricProviderRegistry providers,
        BiometricConfigService configs,
        PunchPayloadParser parser,
        DeviceSignatureVerifier signatures,
        CredentialProtector credentialProtector,
        PunchService punches,
        NotificationService notifications,
        TenantQueryService tenants,
        TenantScopeRunner tenantScope,
        AuditService auditService,
        ObjectMapper objectMapper,
        TransactionTemplate transactionTemplate,
        TenantClock clock,
        HrmProperties properties
    ) {
        this.configRepository = configRepository;
        this.machineRepository = machineRepository;
        this.syncLogRepository = syncLogRepository;
        this.providers = providers;
        this.configs = configs;
        this.parser = parser;
        this.signatures = signatures;
        this.credentialProtector = credentialProtector;
        this.punches = punches;
        this.notifications = notifications;
        this.tenants = tenants;
        this.tenantScope = tenantScope;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        this.tx = transactionTemplate;
        this.clock = clock;
        this.settings = properties.biometrics();
        this.limits = properties.limits();
    }

    @Transactional(readOnly = true)
    public List<BiometricSyncLogDto> getSyncLogs() {
        return syncLogRepository.findByTenantIdOrderByStartedAtUtcDesc(
            TenantContext.requireTenantId(), PageRequest.of(0, limits.historyListLimit())).stream()
            .map(BiometricSyncService::toLogDto).toList();
    }

    // ---- Pull synchronisation ----------------------------------------------------------------

    /** ATT-003: manual synchronisation by an authorized user. */
    public Result<BiometricSyncLogDto> triggerSync(TriggerBiometricSyncRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        BiometricApiConfiguration cfg = tx.execute(s -> configRepository.findByIdAndTenantId(req.apiConfigurationId(), tenantId).orElse(null));
        if (cfg == null) {
            return Result.failure(DomainError.notFound("BIO-003", "Biometric API configuration not found."));
        }
        Result<BiometricProviderAdapter> adapter = pullAdapter(cfg);
        if (adapter.isFailure()) {
            return adapter.propagateFailure();
        }
        LocalDate from = req.fromDate() != null ? req.fromDate() : clock.today(tenantId);
        LocalDate to = req.toDate() != null ? req.toDate() : from;
        if (to.isBefore(from) || ChronoUnit.DAYS.between(from, to) >= limits.maxSyncDays()) {
            return Result.failure(DomainError.validation("BIO-006", "Sync range must be ascending and at most " + limits.maxSyncDays() + " days."));
        }
        return Result.success(toLogDto(executeSync(tenantId, cfg, adapter.getValue(), req.machineId(), from, to, SyncTriggerMode.Manual, null, 0)));
    }

    /** ATT-INT-010: retries the exact date range of an earlier run; duplicates are skipped by hash. */
    public Result<BiometricSyncLogDto> retrySync(UUID syncLogId) {
        UUID tenantId = TenantContext.requireTenantId();
        BiometricSyncLog previous = tx.execute(s -> syncLogRepository.findByIdAndTenantId(syncLogId, tenantId).orElse(null));
        if (previous == null) {
            return Result.failure(DomainError.notFound("BIO-004", "Sync log not found."));
        }
        BiometricApiConfiguration cfg = tx.execute(s -> configRepository.findByIdAndTenantId(previous.getApiConfigurationId(), tenantId).orElse(null));
        if (cfg == null) {
            return Result.failure(DomainError.notFound("BIO-003", "Biometric API configuration missing."));
        }
        Result<BiometricProviderAdapter> adapter = pullAdapter(cfg);
        if (adapter.isFailure()) {
            return adapter.propagateFailure();
        }
        LocalDate from = previous.getRangeFromDate() != null ? previous.getRangeFromDate() : clock.today(tenantId);
        LocalDate to = previous.getRangeToDate() != null ? previous.getRangeToDate() : from;
        return Result.success(toLogDto(executeSync(tenantId, cfg, adapter.getValue(), previous.getBiometricMachineId(), from, to,
            SyncTriggerMode.Retry, previous.getId(), previous.getRetryCount() + 1)));
    }

    /**
     * ATT-002/ATT-INT-005: scheduled pull for every enabled pull integration whose interval elapsed.
     * Returns the number of integrations synchronised.
     */
    public int runScheduledSyncForCurrentTenant() {
        UUID tenantId = TenantContext.requireTenantId();
        int fallback = tenants.settingsFor(tenantId).attendanceAutoSyncIntervalMinutes();
        Instant now = clock.now();
        List<BiometricApiConfiguration> enabled = tx.execute(s -> configRepository.findAllByTenantIdAndIsEnabledTrue(tenantId));
        LocalDate today = clock.today(tenantId);
        int runs = 0;
        for (BiometricApiConfiguration cfg : enabled) {
            BiometricProviderAdapter adapter = providers.resolve(cfg.getProviderType()).filter(BiometricProviderAdapter::supportsPull).orElse(null);
            if (adapter == null) {
                continue;
            }
            int interval = cfg.getSyncIntervalMinutes() != null ? cfg.getSyncIntervalMinutes() : fallback;
            Instant last = tx.execute(s -> syncLogRepository.findTopByTenantIdAndApiConfigurationIdAndTriggerModeInOrderByStartedAtUtcDesc(
                tenantId, cfg.getId(), EnumSet.of(SyncTriggerMode.Scheduled, SyncTriggerMode.Manual)).map(BiometricSyncLog::getStartedAtUtc).orElse(null));
            if (last != null && last.plus(Duration.ofMinutes(interval)).isAfter(now)) {
                continue;
            }
            executeSync(tenantId, cfg, adapter, null, today, today, SyncTriggerMode.Scheduled, null, 0);
            runs++;
        }
        return runs;
    }

    private Result<BiometricProviderAdapter> pullAdapter(BiometricApiConfiguration cfg) {
        BiometricProviderAdapter adapter = providers.resolve(cfg.getProviderType()).orElse(null);
        if (adapter == null) {
            return Result.failure(DomainError.validation("BIO-008", "Provider " + cfg.getProviderType() + " is not available on this server."));
        }
        if (!adapter.supportsPull()) {
            return Result.failure(DomainError.validation("BIO-013", "This integration receives device pushes; there is nothing to pull."));
        }
        return Result.success(adapter);
    }

    private BiometricSyncLog executeSync(UUID tenantId, BiometricApiConfiguration cfg, BiometricProviderAdapter adapter, UUID machineId,
                                         LocalDate from, LocalDate to, SyncTriggerMode mode, UUID parentId, int retryCount) {
        BiometricSyncLog syncLog = tx.execute(s -> startLog(tenantId, cfg.getId(), machineId, mode, from, to, parentId, retryCount));
        PunchPayloadParser.ParseResult fetched;
        try {
            fetched = adapter.fetchPunches(cfg, configs.mapping(cfg), configs.secret(cfg), configs.deviceZone(cfg), from, to);
        } catch (RuntimeException ex) {
            log.warn("Biometric vendor call failed for tenant {} config {}", tenantId, cfg.getId(), ex);
            return tx.execute(s -> fail(tenantId, cfg, syncLog.getId(), safeMessage(ex)));
        }
        return tx.execute(s -> {
            BiometricSyncLog current = syncLogRepository.findById(syncLog.getId()).orElseThrow();
            IngestionResult result = punches.ingest(tenantId, machineId, current.getId(), toInputs(fetched.punches()), cfg.getProviderType().name());
            completeLog(current, result, fetched.rejected());
            if (machineId != null) {
                machineRepository.findByIdAndTenantId(machineId, tenantId).ifPresent(m -> m.setLastSuccessfulSyncUtc(clock.now()));
            }
            return current;
        });
    }

    private BiometricSyncLog fail(UUID tenantId, BiometricApiConfiguration cfg, UUID logId, String message) {
        BiometricSyncLog failed = syncLogRepository.findById(logId).orElseThrow();
        failed.setStatus(SyncLogStatus.Failed);
        failed.setErrorMessage(message);
        failed.setCompletedAtUtc(clock.now());
        notifications.notifyPermissionHolders(tenantId, PermissionsCatalog.Biometrics.MANAGE, NotificationEventType.BiometricSyncFailed,
            "Biometric sync failed: " + cfg.getName(), message + " Retry from the sync log once the vendor is reachable.",
            "BiometricSyncLog", logId.toString());
        return failed;
    }

    // ---- Administrator import ----------------------------------------------------------------

    @Transactional
    public Result<BiometricSyncLogDto> importBatch(ImportBiometricBatchRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        BiometricMachine machine = machineRepository.findByIdAndTenantId(req.machineId(), tenantId).orElse(null);
        if (machine == null) {
            return Result.failure(DomainError.notFound("BIO-005", "Biometric machine not found."));
        }
        LocalDate today = clock.today(tenantId);
        BiometricSyncLog syncLog = startLog(tenantId, machine.getApiConfigurationId(), machine.getId(), SyncTriggerMode.Import, today, today, null, 0);
        IngestionResult result = punches.ingest(tenantId, machine.getId(), syncLog.getId(), toInputs(req.punches()), "Import");
        completeLog(syncLog, result, 0);
        auditService.record(tenantId, "BiometricSyncLog", syncLog.getId(), "Import", null, Map.of("machine", machine.getDeviceCode(),
            "inserted", result.inserted()));
        return Result.success(toLogDto(syncLog));
    }

    // ---- Signed device push ------------------------------------------------------------------

    /** Outcome of a device push: either a sync log or an HTTP-style rejection without detail. */
    public record PushOutcome(BiometricSyncLogDto log, boolean authenticated, String error) {}

    /**
     * Unauthenticated endpoint entry: the device is identified by its machine id and authenticated
     * by the HMAC signature of the raw body. Any failure is reported identically, so callers cannot
     * probe which part was wrong.
     */
    public PushOutcome receiveDevicePush(UUID machineId, String timestampHeader, String signatureHeader, byte[] body) {
        if (body == null || body.length == 0 || body.length > settings.maxPushBytes()) {
            return new PushOutcome(null, true, "Body must be between 1 byte and " + settings.maxPushBytes() + " bytes.");
        }
        BiometricMachine machine = tenantScope.asSystem(() -> tx.execute(s -> machineRepository.findById(machineId).orElse(null)));
        if (machine == null || !machine.isActive() || machine.getWebhookSecretEncrypted() == null
            || !tenants.findSummary(machine.getTenantId()).map(t -> t.isActive()).orElse(false)) {
            return new PushOutcome(null, false, null);
        }
        String secret = credentialProtector.unprotect(machine.getWebhookSecretEncrypted());
        if (!signatures.verify(secret, timestampHeader, signatureHeader, body, clock.now(), settings.deviceSignatureTolerance())) {
            log.warn("Rejected device push for machine {} (bad or expired signature)", machineId);
            return new PushOutcome(null, false, null);
        }
        UUID tenantId = machine.getTenantId();
        return tenantScope.asTenant(tenantId, () -> tx.execute(s -> {
            BiometricMachine m = machineRepository.findByIdAndTenantId(machineId, tenantId).orElseThrow();
            BiometricApiConfiguration cfg = configRepository.findByIdAndTenantId(m.getApiConfigurationId(), tenantId).orElse(null);
            var mapping = cfg != null && cfg.getProviderType() == BiometricProviderType.WebhookPush ? configs.mapping(cfg) : StandardPunchContract.push();
            var zone = cfg != null ? configs.deviceZone(cfg) : clock.zone(tenantId);
            LocalDate today = clock.today(tenantId);
            BiometricSyncLog syncLog = startLog(tenantId, m.getApiConfigurationId(), m.getId(), SyncTriggerMode.Webhook, today, today, null, 0);
            PunchPayloadParser.ParseResult parsed;
            try {
                JsonNode root = objectMapper.readTree(body);
                parsed = parser.parse(root, mapping, zone);
            } catch (JacksonException | IllegalArgumentException ex) {
                syncLog.setStatus(SyncLogStatus.Failed);
                syncLog.setErrorMessage("Push body is not valid JSON for the configured field mapping.");
                syncLog.setCompletedAtUtc(clock.now());
                return new PushOutcome(toLogDto(syncLog), true, syncLog.getErrorMessage());
            }
            IngestionResult result = punches.ingest(tenantId, m.getId(), syncLog.getId(), toInputs(parsed.punches()), "DevicePush");
            completeLog(syncLog, result, parsed.rejected());
            m.setWebhookLastUsedAtUtc(clock.now());
            m.setLastSuccessfulSyncUtc(clock.now());
            return new PushOutcome(toLogDto(syncLog), true, null);
        }));
    }

    // ---- Logs --------------------------------------------------------------------------------

    private BiometricSyncLog startLog(UUID tenantId, UUID configId, UUID machineId, SyncTriggerMode mode,
                                      LocalDate from, LocalDate to, UUID parentId, int retryCount) {
        BiometricSyncLog syncLog = new BiometricSyncLog();
        syncLog.setTenantId(tenantId);
        syncLog.setApiConfigurationId(configId);
        syncLog.setBiometricMachineId(machineId);
        syncLog.setTriggerMode(mode);
        syncLog.setStartedAtUtc(clock.now());
        syncLog.setParentSyncLogId(parentId);
        syncLog.setRetryCount(retryCount);
        syncLog.setRangeFromDate(from);
        syncLog.setRangeToDate(to);
        return syncLogRepository.save(syncLog);
    }

    private void completeLog(BiometricSyncLog syncLog, IngestionResult result, int parseRejected) {
        int rejected = result.rejected() + parseRejected;
        syncLog.setRecordsRetrieved(result.retrieved() + parseRejected);
        syncLog.setRecordsInserted(result.inserted());
        syncLog.setDuplicatesSkipped(result.duplicates());
        syncLog.setUnmappedCount(result.unmapped());
        syncLog.setRejectedCount(rejected);
        syncLog.setErrorMessage(rejected > 0 ? rejected + " record(s) failed validation." : null);
        syncLog.setStatus(result.unmapped() > 0 || rejected > 0 ? SyncLogStatus.PartialFailure : SyncLogStatus.Success);
        syncLog.setCompletedAtUtc(clock.now());
    }

    // ---- TenantUsageProvider ------------------------------------------------------------------

    @Override
    public String metric() {
        return TenantUsageProvider.BIOMETRIC_SYNC_FAILURES_24H;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Long> countByTenant(Collection<UUID> tenantIds) {
        return IdCount.toMap(syncLogRepository.countFailuresByTenant(tenantIds, clock.now().minus(Duration.ofHours(24)), SyncLogStatus.Success));
    }

    /** Module API for analytics. */
    @Transactional(readOnly = true)
    public List<BiometricSyncLogDto> syncLogsBetween(UUID tenantId, Instant from, Instant to) {
        return syncLogRepository.findAllByTenantIdAndStartedAtUtcBetweenOrderByStartedAtUtcDesc(tenantId, from, to).stream()
            .map(BiometricSyncService::toLogDto).toList();
    }

    private static List<PunchInput> toInputs(List<ExternalBiometricPunchPayload> payloads) {
        return payloads == null ? List.of() : payloads.stream()
            .map(p -> new PunchInput(p.biometricEmployeeCode(), p.punchTimestampUtc(), p.eventType())).toList();
    }

    /** Vendor errors are summarised; response bodies are never echoed back to the caller. */
    static String safeMessage(RuntimeException ex) {
        String type = ex.getClass().getSimpleName();
        return type.contains("Timeout") || type.contains("ResourceAccess") ? "Vendor endpoint unreachable or timed out."
            : type.contains("Unauthorized") || type.contains("Forbidden") ? "Vendor rejected the credentials."
            : type.contains("HttpClientError") || type.contains("HttpServerError") ? "Vendor endpoint returned an error status."
            : type.contains("DomainException") ? "Integration URL rejected by outbound policy."
            : ex instanceof IllegalArgumentException ? "Vendor response did not match the field mapping."
            : "Sync failed (" + type + ").";
    }

    static BiometricSyncLogDto toLogDto(BiometricSyncLog l) {
        return new BiometricSyncLogDto(l.getId(), l.getApiConfigurationId(), l.getBiometricMachineId(), l.getTriggerMode(),
            l.getStartedAtUtc(), l.getCompletedAtUtc(), l.getStatus(), l.getRecordsRetrieved(), l.getRecordsInserted(),
            l.getDuplicatesSkipped(), l.getUnmappedCount(), l.getRejectedCount(), l.getErrorMessage(), l.getRetryCount(), l.getParentSyncLogId());
    }
}
