package com.hrm.api.recruitment.service;

import com.hrm.api.recruitment.domain.JobOpening;
import com.hrm.api.recruitment.domain.RecruitmentEnums.ApplicationStage;
import com.hrm.api.recruitment.domain.RecruitmentEnums.OpeningStatus;
import com.hrm.api.recruitment.repository.JobApplicationRepository;
import com.hrm.api.recruitment.repository.JobOpeningRepository;
import com.hrm.api.shared.persistence.IdCount;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only public API of the recruitment module (used by workforce planning). */
@Service
public class RecruitmentQueryService {

    private static final List<OpeningStatus> ACTIVE = List.of(OpeningStatus.Open, OpeningStatus.OnHold);

    private final JobOpeningRepository openingRepository;
    private final JobApplicationRepository applicationRepository;

    public RecruitmentQueryService(JobOpeningRepository openingRepository, JobApplicationRepository applicationRepository) {
        this.openingRepository = openingRepository;
        this.applicationRepository = applicationRepository;
    }

    /** Unfilled positions of open or on-hold openings, per department. */
    @Transactional(readOnly = true)
    public Map<UUID, Long> openPositionsByDepartment(UUID tenantId) {
        Map<UUID, Long> hired = IdCount.toMap(applicationRepository.countByOpeningInStage(tenantId, ApplicationStage.Hired));
        Map<UUID, Long> open = new HashMap<>();
        for (JobOpening o : openingRepository.findAllByTenantIdAndStatusIn(tenantId, ACTIVE)) {
            long remaining = Math.max(0, o.getPositions() - hired.getOrDefault(o.getId(), 0L));
            open.merge(o.getDepartmentId(), remaining, Long::sum);
        }
        return open;
    }
}
