package com.hrm.api.shared.audit;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.web.CorrelationIdFilter;
import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cross-cutting, append-only audit trail (who, what, when, correlation id) used by every feature.
 * Lives in the shared kernel so features do not depend on each other just to audit.
 */
@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);
    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public AuditService(AuditLogRepository auditLogRepository, ObjectMapper objectMapper, Clock clock) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Transactional
    public void record(UUID tenantId, String entityName, Object entityId, String action, Object oldValue, Object newValue) {
        AuditLog log = new AuditLog();
        log.setTenantId(tenantId != null ? tenantId : TenantContext.getTenantId());
        log.setActorUserId(CurrentUser.getUserIdOrNull());
        log.setActorEmail(CurrentUser.getEmailOrSystem());
        log.setEntityName(entityName);
        log.setEntityId(entityId != null ? entityId.toString() : "");
        log.setAction(action);
        log.setOldValuesJson(toJson(oldValue));
        log.setNewValuesJson(toJson(newValue));
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        log.setCorrelationId(correlationId != null ? correlationId : "");
        log.setTimestampUtc(clock.instant());
        auditLogRepository.save(log);
    }

    /** Pages audit entries; {@code tenantId == null} means platform-wide (system scope only). */
    @Transactional(readOnly = true)
    public Page<AuditLog> search(UUID tenantId, String entityName, Pageable pageable) {
        boolean byEntity = entityName != null && !entityName.isBlank();
        if (tenantId == null) {
            return byEntity
                ? auditLogRepository.findAllByEntityNameOrderByTimestampUtcDesc(entityName.trim(), pageable)
                : auditLogRepository.findAllByOrderByTimestampUtcDesc(pageable);
        }
        return byEntity
            ? auditLogRepository.findAllByTenantIdAndEntityNameOrderByTimestampUtcDesc(tenantId, entityName.trim(), pageable)
            : auditLogRepository.findAllByTenantIdOrderByTimestampUtcDesc(tenantId, pageable);
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value instanceof String s ? Map.of("value", s) : value);
        } catch (JacksonException ex) {
            log.warn("Could not serialize {} for the audit trail", value.getClass().getName(), ex);
            return "{\"unserializable\":true}";
        }
    }
}
