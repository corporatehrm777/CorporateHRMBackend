package com.hrm.api.shifts.repository;

import com.hrm.api.shifts.domain.ShiftAssignmentHistory;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShiftAssignmentHistoryRepository extends JpaRepository<ShiftAssignmentHistory, UUID> {
    List<ShiftAssignmentHistory> findByTenantIdOrderByCreatedAtUtcDesc(UUID tenantId, Pageable pageable);
}
