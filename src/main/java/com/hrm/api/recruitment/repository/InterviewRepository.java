package com.hrm.api.recruitment.repository;

import com.hrm.api.recruitment.domain.Interview;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterviewRepository extends JpaRepository<Interview, UUID> {

    Optional<Interview> findByIdAndTenantId(UUID id, UUID tenantId);

    List<Interview> findAllByTenantIdOrderByScheduledAtUtcDesc(UUID tenantId, Pageable pageable);

    List<Interview> findAllByTenantIdAndInterviewerEmployeeIdOrderByScheduledAtUtcDesc(UUID tenantId, UUID interviewerEmployeeId, Pageable pageable);
}
