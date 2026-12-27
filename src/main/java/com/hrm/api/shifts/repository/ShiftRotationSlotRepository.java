package com.hrm.api.shifts.repository;

import com.hrm.api.shifts.domain.ShiftRotationSlot;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShiftRotationSlotRepository extends JpaRepository<ShiftRotationSlot, UUID> {

    List<ShiftRotationSlot> findAllByTenantIdOrderByRotationIdAscSlotIndexAsc(UUID tenantId);

    List<ShiftRotationSlot> findAllByTenantIdAndRotationIdOrderBySlotIndexAsc(UUID tenantId, UUID rotationId);

    @Modifying
    @Query("delete from ShiftRotationSlot s where s.tenantId = :tenantId and s.rotationId = :rotationId")
    void deleteAllForRotation(@Param("tenantId") UUID tenantId, @Param("rotationId") UUID rotationId);
}
