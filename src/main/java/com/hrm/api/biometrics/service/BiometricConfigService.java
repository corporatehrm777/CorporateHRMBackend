package com.hrm.api.biometrics.service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.hrm.api.biometrics.domain.BiometricApiConfiguration;
import com.hrm.api.biometrics.domain.BiometricEnums.BiometricAuthType;
import com.hrm.api.biometrics.domain.BiometricEnums.BiometricProviderType;
import com.hrm.api.biometrics.domain.BiometricEnums.TimestampFormat;
import com.hrm.api.biometrics.domain.BiometricMachine;
import com.hrm.api.biometrics.domain.PunchFieldMapping;
import com.hrm.api.biometrics.dto.BiometricDtos.BiometricApiConfigDto;
import com.hrm.api.biometrics.dto.BiometricDtos.BiometricMachineDto;
import com.hrm.api.biometrics.dto.BiometricDtos.BiometricProviderDto;
import com.hrm.api.biometrics.dto.BiometricDtos.ConnectionTestResultDto;
import com.hrm.api.biometrics.dto.BiometricDtos.DevicePushCredentialDto;
import com.hrm.api.biometrics.dto.BiometricDtos.PunchFieldMappingDto;
import com.hrm.api.biometrics.dto.BiometricDtos.SaveBiometricApiConfigRequest;
import com.hrm.api.biometrics.dto.BiometricDtos.SaveBiometricMachineRequest;
import com.hrm.api.biometrics.integration.BiometricProviderAdapter;
import com.hrm.api.biometrics.integration.BiometricProviderRegistry;
import com.hrm.api.biometrics.integration.StandardPunchContract;
import com.hrm.api.biometrics.repository.BiometricApiConfigurationRepository;
import com.hrm.api.biometrics.repository.BiometricMachineRepository;
import com.hrm.api.organization.dto.OrganizationDtos.BranchSummary;
import com.hrm.api.organization.service.OrganizationDirectory;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.security.CredentialProtector;
import com.hrm.api.shared.security.OutboundUrlPolicy;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import com.hrm.api.tenants.service.TenantQueryService;
import java.security.SecureRandom;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Biometric integration configuration (ATT-INT-001..004, 012), machines per branch (ATT-INT-003)
 * and per-device push credentials. Secrets are encrypted at rest and never returned after creation.
 */
@Service
public class BiometricConfigService {

    private static final Pattern HEADER_NAME = Pattern.compile("^[A-Za-z0-9-]{1,100}$");
    private static final int PUSH_SECRET_BYTES = 32;

    private final BiometricApiConfigurationRepository configRepository;
    private final BiometricMachineRepository machineRepository;
    private final BiometricProviderRegistry providers;
    private final CredentialProtector credentialProtector;
    private final OutboundUrlPolicy urlPolicy;
    private final OrganizationDirectory organization;
    private final TenantQueryService tenants;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate tx;
    private final TenantClock clock;
    private final SecureRandom random = new SecureRandom();

    public BiometricConfigService(
        BiometricApiConfigurationRepository configRepository,
        BiometricMachineRepository machineRepository,
        BiometricProviderRegistry providers,
        CredentialProtector credentialProtector,
        OutboundUrlPolicy urlPolicy,
        OrganizationDirectory organization,
        TenantQueryService tenants,
        AuditService auditService,
        ObjectMapper objectMapper,
        TransactionTemplate transactionTemplate,
        TenantClock clock
    ) {
        this.configRepository = configRepository;
        this.machineRepository = machineRepository;
        this.providers = providers;
        this.credentialProtector = credentialProtector;
        this.urlPolicy = urlPolicy;
        this.organization = organization;
        this.tenants = tenants;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        this.tx = transactionTemplate;
        this.clock = clock;
    }

    // ---- Providers ---------------------------------------------------------------------------

    public List<BiometricProviderDto> getProviders() {
        return Arrays.stream(BiometricProviderType.values()).map(type -> {
            boolean available = providers.isAvailable(type);
            boolean pulls = providers.resolve(type).map(BiometricProviderAdapter::supportsPull).orElse(false);
            PunchFieldMapping mapping = switch (type) {
                case GenericRest -> StandardPunchContract.pull();
                case WebhookPush -> StandardPunchContract.push();
            };
            return new BiometricProviderDto(type, pulls, type == BiometricProviderType.WebhookPush, available, toMappingDto(mapping));
        }).toList();
    }

    // ---- Configurations ----------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<BiometricApiConfigDto> getConfigs() {
        UUID tenantId = TenantContext.requireTenantId();
        int fallback = tenants.settingsFor(tenantId).attendanceAutoSyncIntervalMinutes();
        return configRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream().map(c -> toConfigDto(c, fallback)).toList();
    }

    @Transactional
    public Result<BiometricApiConfigDto> createConfig(SaveBiometricApiConfigRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        if (configRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream().anyMatch(c -> c.getName().equalsIgnoreCase(req.name().trim()))) {
            return Result.failure(DomainError.conflict("BIO-009", "An integration named '" + req.name().trim() + "' already exists."));
        }
        BiometricApiConfiguration cfg = new BiometricApiConfiguration();
        cfg.setTenantId(tenantId);
        Result<Void> applied = apply(cfg, req);
        if (applied.isFailure()) {
            return applied.propagateFailure();
        }
        configRepository.save(cfg);
        BiometricApiConfigDto dto = toConfigDto(cfg, tenants.settingsFor(tenantId).attendanceAutoSyncIntervalMinutes());
        auditService.record(tenantId, "BiometricApiConfiguration", cfg.getId(), "Create", null, dto);
        return Result.success(dto);
    }

    @Transactional
    public Result<BiometricApiConfigDto> updateConfig(UUID id, SaveBiometricApiConfigRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        BiometricApiConfiguration cfg = configRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (cfg == null) {
            return Result.failure(DomainError.notFound("BIO-003", "Biometric API configuration not found."));
        }
        if (configRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .anyMatch(c -> !c.getId().equals(id) && c.getName().equalsIgnoreCase(req.name().trim()))) {
            return Result.failure(DomainError.conflict("BIO-009", "An integration named '" + req.name().trim() + "' already exists."));
        }
        int fallback = tenants.settingsFor(tenantId).attendanceAutoSyncIntervalMinutes();
        BiometricApiConfigDto before = toConfigDto(cfg, fallback);
        Result<Void> applied = apply(cfg, req);
        if (applied.isFailure()) {
            return applied.propagateFailure();
        }
        BiometricApiConfigDto after = toConfigDto(cfg, fallback);
        auditService.record(tenantId, "BiometricApiConfiguration", id,
            req.apiSecretPlaintext() != null && !req.apiSecretPlaintext().isBlank() ? "UpdateWithNewSecret" : "Update", before, after);
        return Result.success(after);
    }

    private Result<Void> apply(BiometricApiConfiguration cfg, SaveBiometricApiConfigRequest req) {
        if (!providers.isAvailable(req.providerType())) {
            return Result.failure(DomainError.validation("BIO-008", "Provider " + req.providerType() + " is not available on this server."));
        }
        boolean pull = req.providerType() != BiometricProviderType.WebhookPush;
        if (pull) {
            Result<java.net.URI> url = urlPolicy.check(req.baseUrl());
            if (url.isFailure()) {
                return url.propagateFailure();
            }
        }
        if (req.authType() == BiometricAuthType.ApiKeyHeader
            && (req.apiKeyHeaderName() == null || !HEADER_NAME.matcher(req.apiKeyHeaderName().trim()).matches())) {
            return Result.failure(DomainError.validation("BIO-010", "API-key authentication needs a valid header name (letters, digits, '-')."));
        }
        if (req.deviceTimeZone() != null && !req.deviceTimeZone().isBlank()) {
            try {
                ZoneId.of(req.deviceTimeZone().trim());
            } catch (DateTimeException ex) {
                return Result.failure(DomainError.validation("BIO-011", "Unknown device time zone '" + req.deviceTimeZone() + "'."));
            }
        }
        PunchFieldMapping mapping = req.fieldMapping() != null ? toMapping(req.fieldMapping())
            : req.providerType() == BiometricProviderType.GenericRest ? StandardPunchContract.pull()
            : req.providerType() == BiometricProviderType.WebhookPush ? StandardPunchContract.push() : null;
        if (mapping != null && mapping.timestampFormat() == TimestampFormat.Pattern) {
            try {
                DateTimeFormatter.ofPattern(mapping.timestampPattern());
            } catch (IllegalArgumentException | NullPointerException ex) {
                return Result.failure(DomainError.validation("BIO-012", "Timestamp pattern is missing or invalid."));
            }
        }
        cfg.setName(req.name().trim());
        cfg.setProviderType(req.providerType());
        cfg.setBaseUrl(pull ? req.baseUrl().trim() : null);
        cfg.setAuthType(req.authType());
        cfg.setApiKeyHeaderName(req.authType() == BiometricAuthType.ApiKeyHeader ? req.apiKeyHeaderName().trim() : null);
        if (req.clearSecret()) {
            cfg.setEncryptedCredentials(null);
        } else if (req.apiSecretPlaintext() != null && !req.apiSecretPlaintext().isBlank()) {
            cfg.setEncryptedCredentials(credentialProtector.protect(req.apiSecretPlaintext()));
        }
        cfg.setSyncIntervalMinutes(req.syncIntervalMinutes());
        cfg.setDeviceTimeZone(req.deviceTimeZone() == null || req.deviceTimeZone().isBlank() ? null : req.deviceTimeZone().trim());
        cfg.setFieldMappingJson(mapping == null ? null : writeMapping(mapping));
        cfg.setEnabled(req.isEnabled());
        return Result.ok();
    }

    /** "Monitor API connectivity": one pull for today without storing anything; runs outside any transaction. */
    public Result<ConnectionTestResultDto> testConnection(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        BiometricApiConfiguration cfg = tx.execute(s -> configRepository.findByIdAndTenantId(id, tenantId).orElse(null));
        if (cfg == null) {
            return Result.failure(DomainError.notFound("BIO-003", "Biometric API configuration not found."));
        }
        BiometricProviderAdapter adapter = providers.resolve(cfg.getProviderType()).orElse(null);
        if (adapter == null || !adapter.supportsPull()) {
            return Result.success(new ConnectionTestResultDto(true, 0, 0,
                "Push integration: devices send signed batches to /api/v1/biometrics/devices/{machineId}/punches."));
        }
        long started = System.nanoTime();
        try {
            var result = adapter.fetchPunches(cfg, mapping(cfg), secret(cfg), deviceZone(cfg), clock.today(tenantId), clock.today(tenantId));
            long millis = (System.nanoTime() - started) / 1_000_000;
            return Result.success(new ConnectionTestResultDto(true, result.punches().size(), millis,
                result.rejected() > 0 ? result.rejected() + " record(s) did not match the field mapping." : "Connection succeeded."));
        } catch (RuntimeException ex) {
            long millis = (System.nanoTime() - started) / 1_000_000;
            return Result.success(new ConnectionTestResultDto(false, 0, millis, BiometricSyncService.safeMessage(ex)));
        }
    }

    // ---- Machines ----------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<BiometricMachineDto> getMachines() {
        UUID tenantId = TenantContext.requireTenantId();
        Map<UUID, String> branchNames = organization.branchNames(tenantId);
        Map<UUID, String> configNames = configRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .collect(Collectors.toMap(BiometricApiConfiguration::getId, BiometricApiConfiguration::getName));
        return machineRepository.findAllByTenantIdOrderByMachineNameAsc(tenantId).stream()
            .map(m -> toMachineDto(m, branchNames.getOrDefault(m.getBranchId(), ""), configNames.getOrDefault(m.getApiConfigurationId(), "")))
            .toList();
    }

    @Transactional
    public Result<BiometricMachineDto> createMachine(SaveBiometricMachineRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        String code = req.deviceCode().trim().toUpperCase(Locale.ROOT);
        if (machineRepository.existsByTenantIdAndDeviceCode(tenantId, code)) {
            return Result.failure(DomainError.conflict("BIO-001", "Device code '" + code + "' already exists."));
        }
        MachineReferences refs = findMachineReferences(tenantId, req);
        if (refs == null) {
            return Result.failure(DomainError.notFound("BIO-002", "Branch or biometric API config not found."));
        }
        BiometricMachine m = new BiometricMachine();
        m.setTenantId(tenantId);
        applyMachine(m, req, code, refs.branch().id(), refs.config().getId());
        machineRepository.save(m);
        BiometricMachineDto dto = toMachineDto(m, refs.branch().name(), refs.config().getName());
        auditService.record(tenantId, "BiometricMachine", m.getId(), "Create", null, dto);
        return Result.success(dto);
    }

    @Transactional
    public Result<BiometricMachineDto> updateMachine(UUID id, SaveBiometricMachineRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        BiometricMachine m = machineRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (m == null) {
            return Result.failure(DomainError.notFound("BIO-005", "Biometric machine not found."));
        }
        String code = req.deviceCode().trim().toUpperCase(Locale.ROOT);
        if (!code.equals(m.getDeviceCode()) && machineRepository.existsByTenantIdAndDeviceCode(tenantId, code)) {
            return Result.failure(DomainError.conflict("BIO-001", "Device code '" + code + "' already exists."));
        }
        MachineReferences refs = findMachineReferences(tenantId, req);
        if (refs == null) {
            return Result.failure(DomainError.notFound("BIO-002", "Branch or biometric API config not found."));
        }
        BiometricMachineDto before = toMachineDto(m, "", "");
        applyMachine(m, req, code, refs.branch().id(), refs.config().getId());
        BiometricMachineDto after = toMachineDto(m, refs.branch().name(), refs.config().getName());
        auditService.record(tenantId, "BiometricMachine", id, "Update", before, after);
        return Result.success(after);
    }

    private MachineReferences findMachineReferences(UUID tenantId, SaveBiometricMachineRequest req) {
        BranchSummary branch = organization.findBranch(tenantId, req.branchId()).orElse(null);
        BiometricApiConfiguration config = configRepository.findByIdAndTenantId(req.apiConfigurationId(), tenantId).orElse(null);
        return branch == null || config == null ? null : new MachineReferences(branch, config);
    }

    private record MachineReferences(BranchSummary branch, BiometricApiConfiguration config) {}

    private static void applyMachine(BiometricMachine m, SaveBiometricMachineRequest req, String code, UUID branchId, UUID configId) {
        m.setBranchId(branchId);
        m.setApiConfigurationId(configId);
        m.setDeviceCode(code);
        m.setMachineName(req.machineName().trim());
        m.setSerialNumber(req.serialNumber() != null ? req.serialNumber().trim() : "");
        m.setIpAddress(req.ipAddress() != null ? req.ipAddress().trim() : "");
        m.setLocationLabel(req.locationLabel() != null ? req.locationLabel().trim() : "");
        m.setActive(req.isActive());
    }

    // ---- Device push credentials -------------------------------------------------------------

    /** Issues (or rotates) the device's push secret; the plaintext is returned only in this response. */
    @Transactional
    public Result<DevicePushCredentialDto> issuePushSecret(UUID machineId) {
        UUID tenantId = TenantContext.requireTenantId();
        BiometricMachine m = machineRepository.findByIdAndTenantId(machineId, tenantId).orElse(null);
        if (m == null) {
            return Result.failure(DomainError.notFound("BIO-005", "Biometric machine not found."));
        }
        byte[] bytes = new byte[PUSH_SECRET_BYTES];
        random.nextBytes(bytes);
        String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        boolean rotated = m.getWebhookSecretEncrypted() != null;
        m.setWebhookSecretEncrypted(credentialProtector.protect(secret));
        m.setWebhookSecretCreatedAtUtc(clock.now());
        m.setWebhookLastUsedAtUtc(null);
        auditService.record(tenantId, "BiometricMachine", machineId, rotated ? "RotatePushSecret" : "IssuePushSecret", null, m.getDeviceCode());
        return Result.success(new DevicePushCredentialDto(machineId, m.getDeviceCode(), pushPath(machineId), secret,
            DeviceSignatureVerifier.TIMESTAMP_HEADER, DeviceSignatureVerifier.SIGNATURE_HEADER,
            DeviceSignatureVerifier.SCHEME + "=hex(HMAC-SHA256(secret, timestamp + \".\" + body))", m.getWebhookSecretCreatedAtUtc()));
    }

    @Transactional
    public Result<BiometricMachineDto> revokePushSecret(UUID machineId) {
        UUID tenantId = TenantContext.requireTenantId();
        BiometricMachine m = machineRepository.findByIdAndTenantId(machineId, tenantId).orElse(null);
        if (m == null) {
            return Result.failure(DomainError.notFound("BIO-005", "Biometric machine not found."));
        }
        m.setWebhookSecretEncrypted(null);
        m.setWebhookSecretCreatedAtUtc(null);
        auditService.record(tenantId, "BiometricMachine", machineId, "RevokePushSecret", null, m.getDeviceCode());
        return Result.success(toMachineDto(m, organization.branchNames(tenantId).getOrDefault(m.getBranchId(), ""), ""));
    }

    public static String pushPath(UUID machineId) {
        return "/api/v1/biometrics/devices/" + machineId + "/punches";
    }

    // ---- Shared helpers (also used by the sync service) --------------------------------------

    PunchFieldMapping mapping(BiometricApiConfiguration cfg) {
        if (cfg.getFieldMappingJson() == null || cfg.getFieldMappingJson().isBlank()) {
            return cfg.getProviderType() == BiometricProviderType.WebhookPush ? StandardPunchContract.push() : StandardPunchContract.pull();
        }
        try {
            return objectMapper.readValue(cfg.getFieldMappingJson(), PunchFieldMapping.class);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Stored field mapping of integration " + cfg.getId() + " is not readable.", ex);
        }
    }

    String secret(BiometricApiConfiguration cfg) {
        return cfg.hasCredentials() ? credentialProtector.unprotect(cfg.getEncryptedCredentials()) : "";
    }

    ZoneId deviceZone(BiometricApiConfiguration cfg) {
        return cfg.getDeviceTimeZone() != null ? ZoneId.of(cfg.getDeviceTimeZone()) : clock.zone(cfg.getTenantId());
    }

    private String writeMapping(PunchFieldMapping mapping) {
        try {
            return objectMapper.writeValueAsString(mapping);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Could not serialize the biometric field mapping.", ex);
        }
    }

    private static PunchFieldMapping toMapping(PunchFieldMappingDto d) {
        return new PunchFieldMapping(d.punchesPath(), d.fromParam(), d.toParam(), d.recordsPointer(), d.employeeCodeField(),
            d.timestampField(), d.timestampFormat(), d.timestampPattern(), d.eventTypeField(), d.eventTypeValues(), d.deviceCodeField());
    }

    private static PunchFieldMappingDto toMappingDto(PunchFieldMapping m) {
        return new PunchFieldMappingDto(m.punchesPath(), m.fromParam(), m.toParam(), m.recordsPointer(), m.employeeCodeField(),
            m.timestampField(), m.timestampFormat(), m.timestampPattern(), m.eventTypeField(), m.eventTypeValues(), m.deviceCodeField());
    }

    private BiometricApiConfigDto toConfigDto(BiometricApiConfiguration c, int fallbackInterval) {
        return new BiometricApiConfigDto(c.getId(), c.getName(), c.getProviderType(), c.getBaseUrl(), c.getAuthType(),
            c.getApiKeyHeaderName(), c.hasCredentials(), c.getSyncIntervalMinutes(),
            c.getSyncIntervalMinutes() != null ? c.getSyncIntervalMinutes() : fallbackInterval, c.getDeviceTimeZone(),
            c.getFieldMappingJson() == null ? null : toMappingDto(mapping(c)), c.isEnabled());
    }

    static BiometricMachineDto toMachineDto(BiometricMachine m, String branchName, String configName) {
        return new BiometricMachineDto(m.getId(), m.getBranchId(), branchName, m.getApiConfigurationId(), configName, m.getDeviceCode(),
            m.getMachineName(), m.getSerialNumber(), m.getIpAddress(), m.getLocationLabel(), m.isActive(), m.getLastSuccessfulSyncUtc(),
            m.getWebhookSecretEncrypted() != null, m.getWebhookSecretCreatedAtUtc(), m.getWebhookLastUsedAtUtc());
    }
}
