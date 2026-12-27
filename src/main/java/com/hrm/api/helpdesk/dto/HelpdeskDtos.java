package com.hrm.api.helpdesk.dto;

import com.hrm.api.helpdesk.domain.HelpdeskEnums;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class HelpdeskDtos {

    private HelpdeskDtos() {}

    public record HelpdeskCategoryDto(UUID id, String code, String name, int slaHours, boolean isActive) {}

    public record SaveHelpdeskCategoryRequest(
        @NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9_-]+$") String code,
        @NotBlank @Size(max = 120) String name,
        @Min(1) @Max(8760) int slaHours,
        boolean isActive
    ) {}

    public record HelpdeskTicketDto(
        UUID id,
        long ticketNumber,
        UUID requesterEmployeeId,
        String requesterName,
        UUID helpdeskCategoryId,
        String categoryName,
        String subject,
        String description,
        HelpdeskEnums.TicketPriority priority,
        HelpdeskEnums.TicketStatus status,
        UUID assigneeUserId,
        String assigneeName,
        Instant createdAtUtc,
        Instant dueAtUtc,
        Instant resolvedAtUtc,
        boolean isOverdue
    ) {}

    public record HelpdeskCommentDto(UUID id, String authorName, String body, boolean isInternal, Instant postedAtUtc) {}

    /** {@code nextStatuses}: the transitions the caller may make (agent or requester workflow). */
    public record HelpdeskTicketDetailDto(
        HelpdeskTicketDto ticket, List<HelpdeskCommentDto> comments, List<HelpdeskEnums.TicketStatus> nextStatuses
    ) {}

    public record RaiseTicketRequest(
        @NotNull UUID helpdeskCategoryId,
        @NotBlank @Size(max = 200) String subject,
        @NotBlank @Size(max = 4000) String description,
        @NotNull HelpdeskEnums.TicketPriority priority
    ) {}

    public record AddCommentRequest(@NotBlank @Size(max = 4000) String body, boolean isInternal) {}

    public record AssignTicketRequest(@NotNull UUID assigneeUserId) {}

    public record ChangeTicketStatusRequest(@NotNull HelpdeskEnums.TicketStatus status, @Size(max = 4000) String note) {}

    public record HelpdeskAgentDto(UUID userId, String fullName) {}
}
