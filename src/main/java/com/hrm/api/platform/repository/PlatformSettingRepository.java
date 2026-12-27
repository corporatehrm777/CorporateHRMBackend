package com.hrm.api.platform.repository;

import com.hrm.api.platform.domain.PlatformSetting;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlatformSettingRepository extends JpaRepository<PlatformSetting, UUID> {

    Optional<PlatformSetting> findFirstByOrderByCreatedAtUtcAsc();
}
