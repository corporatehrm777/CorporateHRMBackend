package com.hrm.api.assistant.dto;

import com.hrm.api.assistant.domain.AssistantEnums;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AssistantDtos {

    private AssistantDtos() {}

    public record KnowledgeArticleDto(UUID id, String title, String category, String content, boolean isPublished, Instant updatedAtUtc) {}

    public record SaveKnowledgeArticleRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 120) String category,
        @NotBlank @Size(max = 8000) String content,
        boolean isPublished
    ) {}

    /** Length is also bounded by {@code hrm.assistant.max-question-length}. */
    public record AskAssistantRequest(@NotBlank @Size(max = 8000) String question) {}

    public record ArticleReferenceDto(UUID id, String title) {}

    public record AssistantAnswerDto(
        UUID id,
        String question,
        String answer,
        AssistantEnums.AnswerMode mode,
        List<ArticleReferenceDto> sources,
        Instant askedAtUtc
    ) {}

    /** What the UI needs to explain how answers are produced. */
    public record AssistantStatusDto(boolean generativeEnabled, boolean personalContextEnabled, int maxQuestionLength) {}
}
