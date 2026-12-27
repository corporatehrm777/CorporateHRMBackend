package com.hrm.api.assistant.controller;

import com.hrm.api.assistant.dto.AssistantDtos.AskAssistantRequest;
import com.hrm.api.assistant.dto.AssistantDtos.AssistantAnswerDto;
import com.hrm.api.assistant.dto.AssistantDtos.AssistantStatusDto;
import com.hrm.api.assistant.dto.AssistantDtos.KnowledgeArticleDto;
import com.hrm.api.assistant.dto.AssistantDtos.SaveKnowledgeArticleRequest;
import com.hrm.api.assistant.service.AssistantService;
import com.hrm.api.shared.security.PermissionsCatalog.Assistant;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.web.ResultResponseMapper;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/assistant")
public class AssistantController {

    private final AssistantService assistant;

    public AssistantController(AssistantService assistant) {
        this.assistant = assistant;
    }

    @GetMapping("/status")
    @RequiresPermission({Assistant.USE, Assistant.MANAGE_KNOWLEDGE})
    public AssistantStatusDto getStatus() {
        return assistant.getStatus();
    }

    @PostMapping("/ask")
    @RequiresPermission(Assistant.USE)
    public ResponseEntity<AssistantAnswerDto> ask(@Valid @RequestBody AskAssistantRequest req) {
        return ResultResponseMapper.toResponse(assistant.ask(req));
    }

    @GetMapping("/history")
    @RequiresPermission(Assistant.USE)
    public List<AssistantAnswerDto> getHistory() {
        return assistant.getHistory();
    }

    @GetMapping("/articles")
    @RequiresPermission({Assistant.USE, Assistant.MANAGE_KNOWLEDGE})
    public List<KnowledgeArticleDto> getArticles() {
        return assistant.getArticles();
    }

    @PostMapping("/articles")
    @RequiresPermission(Assistant.MANAGE_KNOWLEDGE)
    public ResponseEntity<KnowledgeArticleDto> createArticle(@Valid @RequestBody SaveKnowledgeArticleRequest req) {
        return ResultResponseMapper.toCreated(assistant.saveArticle(null, req), a -> "/api/v1/assistant/articles/" + a.id());
    }

    @PutMapping("/articles/{id}")
    @RequiresPermission(Assistant.MANAGE_KNOWLEDGE)
    public ResponseEntity<KnowledgeArticleDto> updateArticle(@PathVariable UUID id, @Valid @RequestBody SaveKnowledgeArticleRequest req) {
        return ResultResponseMapper.toResponse(assistant.saveArticle(id, req));
    }
}
