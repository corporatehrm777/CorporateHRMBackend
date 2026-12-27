package com.hrm.api.communications.repository;

import com.hrm.api.communications.domain.CommunicationEnums.NotificationEventType;
import com.hrm.api.communications.domain.NotificationSetting;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationSettingRepository extends JpaRepository<NotificationSetting, UUID> {

    List<NotificationSetting> findAllByTenantId(UUID tenantId);

    Optional<NotificationSetting> findByTenantIdAndEventType(UUID tenantId, NotificationEventType eventType);
}
