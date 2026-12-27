package com.hrm.api.organization.controller;

import com.hrm.api.organization.dto.OrganizationDtos.BranchDto;
import com.hrm.api.organization.dto.OrganizationDtos.CreateOrgHierarchyNodeRequest;
import com.hrm.api.organization.dto.OrganizationDtos.CreateStateRequest;
import com.hrm.api.organization.dto.OrganizationDtos.DepartmentDto;
import com.hrm.api.organization.dto.OrganizationDtos.DesignationDto;
import com.hrm.api.organization.dto.OrganizationDtos.OrgHierarchyNodeDto;
import com.hrm.api.organization.dto.OrganizationDtos.SaveBranchRequest;
import com.hrm.api.organization.dto.OrganizationDtos.SaveDepartmentRequest;
import com.hrm.api.organization.dto.OrganizationDtos.SaveDesignationRequest;
import com.hrm.api.organization.dto.OrganizationDtos.StateDto;
import com.hrm.api.organization.service.OrganizationService;
import com.hrm.api.shared.security.PermissionsCatalog;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/organization")
public class OrganizationController {

    private final OrganizationService service;

    public OrganizationController(OrganizationService service) {
        this.service = service;
    }

    @GetMapping("/states")
    @RequiresPermission(PermissionsCatalog.Organization.READ)
    public List<StateDto> getStates() {
        return service.getStates();
    }

    @PostMapping("/states")
    @RequiresPermission(PermissionsCatalog.Organization.MANAGE)
    public ResponseEntity<StateDto> createState(@Valid @RequestBody CreateStateRequest req) {
        return ResultResponseMapper.toCreated(service.createState(req), s -> "/api/v1/organization/states/" + s.id());
    }

    @PutMapping("/states/{id}")
    @RequiresPermission(PermissionsCatalog.Organization.MANAGE)
    public ResponseEntity<StateDto> updateState(@PathVariable UUID id, @Valid @RequestBody CreateStateRequest req) {
        return ResultResponseMapper.toResponse(service.updateState(id, req));
    }

    @GetMapping("/branches")
    @RequiresPermission(PermissionsCatalog.Organization.READ)
    public List<BranchDto> getBranches() {
        return service.getBranches();
    }

    @PostMapping("/branches")
    @RequiresPermission(PermissionsCatalog.Organization.MANAGE)
    public ResponseEntity<BranchDto> createBranch(@Valid @RequestBody SaveBranchRequest req) {
        return ResultResponseMapper.toCreated(service.createBranch(req), b -> "/api/v1/organization/branches/" + b.id());
    }

    @PutMapping("/branches/{id}")
    @RequiresPermission(PermissionsCatalog.Organization.MANAGE)
    public ResponseEntity<BranchDto> updateBranch(@PathVariable UUID id, @Valid @RequestBody SaveBranchRequest req) {
        return ResultResponseMapper.toResponse(service.updateBranch(id, req));
    }

    @PutMapping("/branches/{id}/activation")
    @RequiresPermission(PermissionsCatalog.Organization.MANAGE)
    public ResponseEntity<BranchDto> setBranchActivation(@PathVariable UUID id, @RequestParam boolean isActive) {
        return ResultResponseMapper.toResponse(service.setBranchActivation(id, isActive));
    }

    @GetMapping("/departments")
    @RequiresPermission(PermissionsCatalog.Organization.READ)
    public List<DepartmentDto> getDepartments() {
        return service.getDepartments();
    }

    @PostMapping("/departments")
    @RequiresPermission(PermissionsCatalog.Organization.MANAGE)
    public ResponseEntity<DepartmentDto> createDepartment(@Valid @RequestBody SaveDepartmentRequest req) {
        return ResultResponseMapper.toCreated(service.createDepartment(req), d -> "/api/v1/organization/departments/" + d.id());
    }

    @PutMapping("/departments/{id}")
    @RequiresPermission(PermissionsCatalog.Organization.MANAGE)
    public ResponseEntity<DepartmentDto> updateDepartment(@PathVariable UUID id, @Valid @RequestBody SaveDepartmentRequest req) {
        return ResultResponseMapper.toResponse(service.updateDepartment(id, req));
    }

    @PutMapping("/departments/{id}/activation")
    @RequiresPermission(PermissionsCatalog.Organization.MANAGE)
    public ResponseEntity<DepartmentDto> setDepartmentActivation(@PathVariable UUID id, @RequestParam boolean isActive) {
        return ResultResponseMapper.toResponse(service.setDepartmentActivation(id, isActive));
    }

    @GetMapping("/designations")
    @RequiresPermission(PermissionsCatalog.Organization.READ)
    public List<DesignationDto> getDesignations() {
        return service.getDesignations();
    }

    @PostMapping("/designations")
    @RequiresPermission(PermissionsCatalog.Organization.MANAGE)
    public ResponseEntity<DesignationDto> createDesignation(@Valid @RequestBody SaveDesignationRequest req) {
        return ResultResponseMapper.toCreated(service.createDesignation(req), d -> "/api/v1/organization/designations/" + d.id());
    }

    @PutMapping("/designations/{id}")
    @RequiresPermission(PermissionsCatalog.Organization.MANAGE)
    public ResponseEntity<DesignationDto> updateDesignation(@PathVariable UUID id, @Valid @RequestBody SaveDesignationRequest req) {
        return ResultResponseMapper.toResponse(service.updateDesignation(id, req));
    }

    @PutMapping("/designations/{id}/activation")
    @RequiresPermission(PermissionsCatalog.Organization.MANAGE)
    public ResponseEntity<DesignationDto> setDesignationActivation(@PathVariable UUID id, @RequestParam boolean isActive) {
        return ResultResponseMapper.toResponse(service.setDesignationActivation(id, isActive));
    }

    @GetMapping("/hierarchy")
    @RequiresPermission(PermissionsCatalog.Organization.READ)
    public List<OrgHierarchyNodeDto> getHierarchy() {
        return service.getHierarchy();
    }

    @PostMapping("/hierarchy")
    @RequiresPermission(PermissionsCatalog.Organization.MANAGE)
    public ResponseEntity<OrgHierarchyNodeDto> createHierarchyNode(@Valid @RequestBody CreateOrgHierarchyNodeRequest req) {
        return ResultResponseMapper.toCreated(service.createHierarchyNode(req), n -> "/api/v1/organization/hierarchy/" + n.id());
    }
}
