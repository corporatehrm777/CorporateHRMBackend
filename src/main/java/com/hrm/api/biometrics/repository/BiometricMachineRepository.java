package com.hrm.api.biometrics.repository;

import com.hrm.api.biometrics.domain.BiometricMachine;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BiometricMachineRepository extends JpaRepository<BiometricMachine, UUID> {
    List<BiometricMachine> findAllByTenantIdOrderByMachineNameAsc(UUID tenantId);
    boolean existsByTenantIdAndDeviceCode(UUID tenantId, String deviceCode);
    Optional<BiometricMachine> findByIdAndTenantId(UUID id, UUID tenantId);
}
