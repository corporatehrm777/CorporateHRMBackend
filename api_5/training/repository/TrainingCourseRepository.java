package com.hrm.api.training.repository;

import com.hrm.api.training.domain.TrainingCourse;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainingCourseRepository extends JpaRepository<TrainingCourse, UUID> {

    Optional<TrainingCourse> findByIdAndTenantId(UUID id, UUID tenantId);

    List<TrainingCourse> findAllByTenantIdOrderByTitleAsc(UUID tenantId);

    boolean existsByTenantIdAndCodeIgnoreCaseAndIdNot(UUID tenantId, String code, UUID id);
}
