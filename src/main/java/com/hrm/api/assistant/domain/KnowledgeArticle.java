package com.hrm.api.assistant.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/** HR-authored policy or FAQ content that grounds the assistant's answers. */
@Entity
@Table(name = "knowledge_articles", indexes = @Index(name = "ix_knowledge_articles_published", columnList = "tenant_id, is_published"))
public class KnowledgeArticle extends TenantScopedEntity {

    @Column(name = "title", nullable = false, length = 200)
    private String title = "";

    @Column(name = "category", length = 120)
    private String category = "";

    @Column(name = "content", nullable = false, length = 8000)
    private String content = "";

    @Column(name = "is_published", nullable = false)
    private boolean isPublished;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public boolean isPublished() { return isPublished; }
    public void setPublished(boolean published) { isPublished = published; }
}
