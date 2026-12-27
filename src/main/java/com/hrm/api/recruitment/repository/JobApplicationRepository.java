package com.hrm.api.recruitment.repository;

import com.hrm.api.recruitment.domain.JobApplication;
import com.hrm.api.recruitment.domain.RecruitmentEnums.ApplicationStage;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.hrm.api.shared.persistence.IdCount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JobApplicationRepository extends JpaRepository<JobApplication, UUID> {

    Optional<JobApplication> findByIdAndTenantId(UUID id, UUID tenantId);

    List<JobApplication> findAllByTenantIdOrderByAppliedOnDesc(UUID tenantId);

    List<JobApplication> findAllByTenantIdAndJobOpeningIdOrderByAppliedOnDesc(UUID tenantId, UUID jobOpeningId);

    List<JobApplication> findAllByTenantIdAndIdIn(UUID tenantId, Collection<UUID> ids);

    boolean existsByTenantIdAndJobOpeningIdAndCandidateId(UUID tenantId, UUID jobOpeningId, UUID candidateId);

    long countByTenantIdAndJobOpeningIdAndStage(UUID tenantId, UUID jobOpeningId, ApplicationStage stage);

    @Query("select a.jobOpeningId as id, count(a) as total from JobApplication a where a.tenantId = :tenantId and a.stage = :stage group by a.jobOpeningId")
    List<IdCount> countByOpeningInStage(@Param("tenantId") UUID tenantId, @Param("stage") ApplicationStage stage);
}
