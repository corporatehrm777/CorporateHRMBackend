package com.hrm.api.recruitment.repository;

import com.hrm.api.recruitment.domain.JobOpening;
import com.hrm.api.recruitment.domain.RecruitmentEnums.OpeningStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JobOpeningRepository extends JpaRepository<JobOpening, UUID> {

    Optional<JobOpening> findByIdAndTenantId(UUID id, UUID tenantId);

    List<JobOpening> findAllByTenantIdOrderByCreatedAtUtcDesc(UUID tenantId);

    List<JobOpening> findAllByTenantIdAndIdIn(UUID tenantId, Collection<UUID> ids);

    List<JobOpening> findAllByTenantIdAndStatusIn(UUID tenantId, Collection<OpeningStatus> statuses);

    boolean existsByTenantIdAndCodeIgnoreCaseAndIdNot(UUID tenantId, String code, UUID id);
}
