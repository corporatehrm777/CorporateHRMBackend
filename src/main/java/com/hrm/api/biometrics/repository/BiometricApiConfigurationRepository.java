package com.hrm.api.biometrics.repository;

import com.hrm.api.biometrics.domain.BiometricApiConfiguration;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BiometricApiConfigurationRepository extends JpaRepository<BiometricApiConfiguration, UUID> {
    List<BiometricApiConfiguration> findAllByTenantIdOrderByNameAsc(UUID tenantId);
    List<BiometricApiConfiguration> findAllByTenantIdAndIsEnabledTrue(UUID tenantId);
    Optional<BiometricApiConfiguration> findByIdAndTenantId(UUID id, UUID tenantId);
}
