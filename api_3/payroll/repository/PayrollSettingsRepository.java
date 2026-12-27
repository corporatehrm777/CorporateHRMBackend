package com.hrm.api.payroll.repository;

import com.hrm.api.payroll.domain.PayrollSettings;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PayrollSettingsRepository extends JpaRepository<PayrollSettings, UUID> {

    Optional<PayrollSettings> findByTenantId(UUID tenantId);
}
