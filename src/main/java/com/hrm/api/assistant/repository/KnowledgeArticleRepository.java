package com.hrm.api.assistant.repository;

import com.hrm.api.assistant.domain.KnowledgeArticle;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface KnowledgeArticleRepository extends JpaRepository<KnowledgeArticle, UUID> {

    Optional<KnowledgeArticle> findByIdAndTenantId(UUID id, UUID tenantId);

    List<KnowledgeArticle> findAllByTenantIdOrderByTitleAsc(UUID tenantId);

    List<KnowledgeArticle> findAllByTenantIdAndIsPublishedTrueOrderByTitleAsc(UUID tenantId);

    List<KnowledgeArticle> findAllByTenantIdAndIsPublishedTrueOrderByUpdatedAtUtcDesc(UUID tenantId, Pageable pageable);

    List<KnowledgeArticle> findAllByTenantIdAndIdIn(UUID tenantId, Collection<UUID> ids);
}
