package com.hrm.api.training.repository;

import com.hrm.api.shared.persistence.IdCount;
import com.hrm.api.training.domain.TrainingEnrollment;
import com.hrm.api.training.domain.TrainingEnums.EnrollmentStatus;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TrainingEnrollmentRepository extends JpaRepository<TrainingEnrollment, UUID> {

    Optional<TrainingEnrollment> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<TrainingEnrollment> findByTenantIdAndTrainingSessionIdAndEmployeeId(UUID tenantId, UUID sessionId, UUID employeeId);

    List<TrainingEnrollment> findAllByTenantIdAndTrainingSessionId(UUID tenantId, UUID sessionId);

    List<TrainingEnrollment> findAllByTenantIdAndEmployeeId(UUID tenantId, UUID employeeId);

    long countByTenantIdAndTrainingSessionIdAndStatusIn(UUID tenantId, UUID sessionId, Collection<EnrollmentStatus> statuses);

    @Query("select e.trainingSessionId as id, count(e) as total from TrainingEnrollment e "
        + "where e.tenantId = :tenantId and e.status in :statuses group by e.trainingSessionId")
    List<IdCount> countSeatsBySession(@Param("tenantId") UUID tenantId, @Param("statuses") Collection<EnrollmentStatus> statuses);
}
