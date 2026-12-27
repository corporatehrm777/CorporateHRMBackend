package com.hrm.api.employees.controller;

import com.hrm.api.employees.domain.EmployeeEnums;
import com.hrm.api.employees.dto.EmployeeDtos.CreateEmployeeRequest;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeDetailDto;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeDocumentDto;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeListItemDto;
import com.hrm.api.employees.dto.EmployeeDtos.TransferEmployeeRequest;
import com.hrm.api.employees.dto.EmployeeDtos.UpdateEmployeeRequest;
import com.hrm.api.employees.service.EmployeeCommandService;
import com.hrm.api.employees.service.EmployeeDocumentService;
import com.hrm.api.employees.service.EmployeeQueryService;
import com.hrm.api.shared.security.PermissionsCatalog.Employees;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.storage.StoredFiles;
import com.hrm.api.shared.web.PagedResult;
import com.hrm.api.shared.web.FileResponses;
import com.hrm.api.shared.web.ResultResponseMapper;
import com.hrm.api.employees.dto.EmployeeDtos.UpdateDocumentMetadataRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/employees")
public class EmployeesController {

    private final EmployeeQueryService queries;
    private final EmployeeCommandService commands;
    private final EmployeeDocumentService documents;

    public EmployeesController(EmployeeQueryService queries, EmployeeCommandService commands, EmployeeDocumentService documents) {
        this.queries = queries;
        this.commands = commands;
        this.documents = documents;
    }

    @GetMapping
    @RequiresPermission({Employees.READ_OWN, Employees.READ_TEAM, Employees.READ_ALL})
    public PagedResult<EmployeeListItemDto> search(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) UUID branchId,
        @RequestParam(required = false) UUID departmentId,
        @RequestParam(required = false) UUID designationId,
        @RequestParam(required = false) EmployeeEnums.EmploymentStatus status,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(required = false) Integer pageSize
    ) {
        return queries.search(search, branchId, departmentId, designationId, status, page, pageSize);
    }

    @GetMapping("/me")
    @RequiresPermission(Employees.READ_OWN)
    public ResponseEntity<EmployeeDetailDto> getMe() {
        return ResultResponseMapper.toResponse(queries.getMe());
    }

    @GetMapping("/{id}")
    @RequiresPermission({Employees.READ_OWN, Employees.READ_TEAM, Employees.READ_ALL})
    public ResponseEntity<EmployeeDetailDto> getById(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(queries.getById(id));
    }

    @PostMapping
    @RequiresPermission(Employees.WRITE)
    public ResponseEntity<EmployeeDetailDto> create(@Valid @RequestBody CreateEmployeeRequest req) {
        return ResultResponseMapper.toCreated(commands.createEmployee(req), e -> "/api/v1/employees/" + e.id());
    }

    @PutMapping("/{id}")
    @RequiresPermission(Employees.WRITE)
    public ResponseEntity<EmployeeDetailDto> update(@PathVariable UUID id, @Valid @RequestBody UpdateEmployeeRequest req) {
        return ResultResponseMapper.toResponse(commands.updateEmployee(id, req));
    }

    @PostMapping("/{id}/transfer")
    @RequiresPermission(Employees.WRITE)
    public ResponseEntity<EmployeeDetailDto> transfer(@PathVariable UUID id, @Valid @RequestBody TransferEmployeeRequest req) {
        return ResultResponseMapper.toResponse(commands.transfer(id, req));
    }

    @PostMapping(value = "/{id}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequiresPermission(Employees.WRITE)
    public ResponseEntity<EmployeeDocumentDto> uploadDocument(
        @PathVariable UUID id,
        @RequestParam(required = false) String title,
        @RequestParam(defaultValue = "Other") EmployeeEnums.DocumentCategory category,
        @RequestParam(defaultValue = "false") boolean isConfidential,
        @RequestPart("file") MultipartFile file
    ) {
        return ResultResponseMapper.toCreated(documents.upload(id, title, category, isConfidential, file),
            doc -> "/api/v1/employees/" + id + "/documents/" + doc.id());
    }

    @GetMapping("/{id}/documents")
    @RequiresPermission({Employees.READ_OWN, Employees.READ_TEAM, Employees.READ_ALL})
    public ResponseEntity<List<EmployeeDocumentDto>> listDocuments(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(documents.list(id));
    }

    @GetMapping("/{id}/documents/{documentId}/versions")
    @RequiresPermission({Employees.READ_OWN, Employees.READ_TEAM, Employees.READ_ALL})
    public ResponseEntity<List<EmployeeDocumentDto>> documentVersions(@PathVariable UUID id, @PathVariable UUID documentId) {
        return ResultResponseMapper.toResponse(documents.versions(id, documentId));
    }

    @PostMapping(value = "/{id}/documents/{documentId}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequiresPermission(Employees.WRITE)
    public ResponseEntity<EmployeeDocumentDto> uploadDocumentVersion(
        @PathVariable UUID id,
        @PathVariable UUID documentId,
        @RequestParam(required = false) String notes,
        @RequestPart("file") MultipartFile file
    ) {
        return ResultResponseMapper.toCreated(documents.uploadVersion(id, documentId, notes, file),
            doc -> "/api/v1/employees/" + id + "/documents/" + doc.id());
    }

    @PutMapping("/{id}/documents/{documentId}")
    @RequiresPermission(Employees.WRITE)
    public ResponseEntity<EmployeeDocumentDto> updateDocument(@PathVariable UUID id, @PathVariable UUID documentId,
                                                              @Valid @RequestBody UpdateDocumentMetadataRequest req) {
        return ResultResponseMapper.toResponse(documents.updateMetadata(id, documentId, req));
    }

    @DeleteMapping("/{id}/documents/{documentId}")
    @RequiresPermission(Employees.WRITE)
    public ResponseEntity<Void> archiveDocument(@PathVariable UUID id, @PathVariable UUID documentId) {
        return ResultResponseMapper.toResponse(documents.archive(id, documentId));
    }

    @GetMapping("/{id}/documents/{documentId}/download")
    @RequiresPermission({Employees.READ_OWN, Employees.READ_TEAM, Employees.READ_ALL})
    public ResponseEntity<Resource> downloadDocument(@PathVariable UUID id, @PathVariable UUID documentId) {
        StoredFiles.DownloadedFile doc = documents.download(id, documentId).orElseThrow();
        return FileResponses.attachment(doc.fileName(), doc.contentType(), doc.content());
    }
}
