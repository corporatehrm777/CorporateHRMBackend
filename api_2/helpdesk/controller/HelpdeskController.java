package com.hrm.api.helpdesk.controller;

import com.hrm.api.helpdesk.dto.HelpdeskDtos.AddCommentRequest;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.AssignTicketRequest;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.ChangeTicketStatusRequest;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.HelpdeskAgentDto;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.HelpdeskCategoryDto;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.HelpdeskTicketDetailDto;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.HelpdeskTicketDto;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.RaiseTicketRequest;
import com.hrm.api.helpdesk.dto.HelpdeskDtos.SaveHelpdeskCategoryRequest;
import com.hrm.api.helpdesk.service.HelpdeskService;
import com.hrm.api.shared.security.PermissionsCatalog.Helpdesk;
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
@RequestMapping("/api/v1/helpdesk")
public class HelpdeskController {

    private final HelpdeskService helpdesk;

    public HelpdeskController(HelpdeskService helpdesk) {
        this.helpdesk = helpdesk;
    }

    @GetMapping("/categories")
    @RequiresPermission({Helpdesk.RAISE, Helpdesk.AGENT, Helpdesk.MANAGE})
    public List<HelpdeskCategoryDto> getCategories() {
        return helpdesk.getCategories();
    }

    @PostMapping("/categories")
    @RequiresPermission(Helpdesk.MANAGE)
    public ResponseEntity<HelpdeskCategoryDto> createCategory(@Valid @RequestBody SaveHelpdeskCategoryRequest req) {
        return ResultResponseMapper.toCreated(helpdesk.saveCategory(null, req), c -> "/api/v1/helpdesk/categories/" + c.id());
    }

    @PutMapping("/categories/{id}")
    @RequiresPermission(Helpdesk.MANAGE)
    public ResponseEntity<HelpdeskCategoryDto> updateCategory(@PathVariable UUID id, @Valid @RequestBody SaveHelpdeskCategoryRequest req) {
        return ResultResponseMapper.toResponse(helpdesk.saveCategory(id, req));
    }

    @GetMapping("/agents")
    @RequiresPermission(Helpdesk.AGENT)
    public List<HelpdeskAgentDto> getAgents() {
        return helpdesk.getAgents();
    }

    @GetMapping("/tickets")
    @RequiresPermission({Helpdesk.RAISE, Helpdesk.AGENT})
    public List<HelpdeskTicketDto> getTickets() {
        return helpdesk.getTickets();
    }

    @PostMapping("/tickets")
    @RequiresPermission(Helpdesk.RAISE)
    public ResponseEntity<HelpdeskTicketDto> raise(@Valid @RequestBody RaiseTicketRequest req) {
        return ResultResponseMapper.toCreated(helpdesk.raise(req), t -> "/api/v1/helpdesk/tickets/" + t.id());
    }

    @GetMapping("/tickets/{id}")
    @RequiresPermission({Helpdesk.RAISE, Helpdesk.AGENT})
    public ResponseEntity<HelpdeskTicketDetailDto> getTicket(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(helpdesk.getTicket(id));
    }

    @PostMapping("/tickets/{id}/comments")
    @RequiresPermission({Helpdesk.RAISE, Helpdesk.AGENT})
    public ResponseEntity<HelpdeskTicketDetailDto> addComment(@PathVariable UUID id, @Valid @RequestBody AddCommentRequest req) {
        return ResultResponseMapper.toResponse(helpdesk.addComment(id, req));
    }

    @PostMapping("/tickets/{id}/assign")
    @RequiresPermission(Helpdesk.AGENT)
    public ResponseEntity<HelpdeskTicketDto> assign(@PathVariable UUID id, @Valid @RequestBody AssignTicketRequest req) {
        return ResultResponseMapper.toResponse(helpdesk.assign(id, req));
    }

    @PostMapping("/tickets/{id}/status")
    @RequiresPermission({Helpdesk.RAISE, Helpdesk.AGENT})
    public ResponseEntity<HelpdeskTicketDto> changeStatus(@PathVariable UUID id, @Valid @RequestBody ChangeTicketStatusRequest req) {
        return ResultResponseMapper.toResponse(helpdesk.changeStatus(id, req));
    }
}
