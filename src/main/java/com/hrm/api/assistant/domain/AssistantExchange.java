package com.hrm.api.assistant.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** One question and answer, kept for the asker's history and for audit. */
@Entity
@Table(name = "assistant_exchanges", indexes = @Index(name = "ix_assistant_exchanges_user", columnList = "tenant_id, user_id, asked_at_utc"))
public class AssistantExchange extends TenantScopedEntity {

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "question", nullable = false, length = 8000)
    private String question = "";

    @Column(name = "answer", nullable = false, length = 8000)
    private String answer = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "mode", nullable = false, length = 24)
    private AssistantEnums.AnswerMode mode = AssistantEnums.AnswerMode.KnowledgeSearch;

    /** Comma-separated ids of the articles used as context. */
    @Column(name = "source_article_ids", length = 2000)
    private String sourceArticleIds = "";

    @Column(name = "asked_at_utc", nullable = false)
    private Instant askedAtUtc;

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }
    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }
    public AssistantEnums.AnswerMode getMode() { return mode; }
    public void setMode(AssistantEnums.AnswerMode mode) { this.mode = mode; }
    public String getSourceArticleIds() { return sourceArticleIds; }
    public void setSourceArticleIds(String sourceArticleIds) { this.sourceArticleIds = sourceArticleIds; }
    public Instant getAskedAtUtc() { return askedAtUtc; }
    public void setAskedAtUtc(Instant askedAtUtc) { this.askedAtUtc = askedAtUtc; }
}
