package com.hrm.api.recruitment.repository;

import com.hrm.api.recruitment.domain.Candidate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CandidateRepository extends JpaRepository<Candidate, UUID> {

    Optional<Candidate> findByIdAndTenantId(UUID id, UUID tenantId);

    List<Candidate> findAllByTenantIdOrderByFullNameAsc(UUID tenantId);

    List<Candidate> findAllByTenantIdAndIdIn(UUID tenantId, Collection<UUID> ids);

    boolean existsByTenantIdAndEmailIgnoreCaseAndIdNot(UUID tenantId, String email, UUID id);
}
