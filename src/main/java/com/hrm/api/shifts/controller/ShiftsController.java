package com.hrm.api.shifts.controller;

import com.hrm.api.shared.security.PermissionsCatalog;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.web.ResultResponseMapper;
import com.hrm.api.shifts.domain.ShiftEnums.ShiftAssignmentLevel;
import com.hrm.api.shifts.dto.ShiftDtos.CreateShiftAssignmentRequest;
import com.hrm.api.shifts.dto.ShiftDtos.EffectiveEmployeeShiftDto;
import com.hrm.api.shifts.dto.ShiftDtos.EndShiftAssignmentRequest;
import com.hrm.api.shifts.dto.ShiftDtos.SaveShiftPolicyRequest;
import com.hrm.api.shifts.dto.ShiftDtos.SaveShiftRequest;
import com.hrm.api.shifts.dto.ShiftDtos.SaveShiftRotationRequest;
import com.hrm.api.shifts.dto.ShiftDtos.SaveWeeklyOffRequest;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftAssignmentDto;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftAssignmentHistoryDto;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftDto;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftPolicyDto;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftRotationDto;
import com.hrm.api.shifts.dto.ShiftDtos.WeeklyOffConfigDto;
import com.hrm.api.shifts.service.ShiftAssignmentService;
import com.hrm.api.shifts.service.ShiftRotationService;
import com.hrm.api.shifts.service.ShiftService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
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
@RequestMapping("/api/v1/shifts")
public class ShiftsController {

    private final ShiftService shiftService;
    private final ShiftAssignmentService assignmentService;
    private final ShiftRotationService rotationService;

    public ShiftsController(ShiftService shiftService, ShiftAssignmentService assignmentService, ShiftRotationService rotationService) {
        this.shiftService = shiftService;
        this.assignmentService = assignmentService;
        this.rotationService = rotationService;
    }

    @GetMapping
    @RequiresPermission(PermissionsCatalog.Shifts.READ)
    public List<ShiftDto> getShifts() {
        return shiftService.getShifts();
    }

    @PostMapping
    @RequiresPermission(PermissionsCatalog.Shifts.MANAGE)
    public ResponseEntity<ShiftDto> createShift(@Valid @RequestBody SaveShiftRequest req) {
        return ResultResponseMapper.toCreated(shiftService.createShift(req), s -> "/api/v1/shifts/" + s.id());
    }

    @PutMapping("/{id}")
    @RequiresPermission(PermissionsCatalog.Shifts.MANAGE)
    public ResponseEntity<ShiftDto> updateShift(@PathVariable UUID id, @Valid @RequestBody SaveShiftRequest req) {
        return ResultResponseMapper.toResponse(shiftService.updateShift(id, req));
    }

    @GetMapping("/policies")
    @RequiresPermission(PermissionsCatalog.Shifts.READ)
    public List<ShiftPolicyDto> getPolicies() {
        return shiftService.getPolicies();
    }

    @PostMapping("/policies")
    @RequiresPermission(PermissionsCatalog.Shifts.MANAGE)
    public ResponseEntity<ShiftPolicyDto> createPolicy(@Valid @RequestBody SaveShiftPolicyRequest req) {
        return ResultResponseMapper.toCreated(shiftService.createPolicy(req), p -> "/api/v1/shifts/policies/" + p.id());
    }

    @PutMapping("/policies/{id}")
    @RequiresPermission(PermissionsCatalog.Shifts.MANAGE)
    public ResponseEntity<ShiftPolicyDto> updatePolicy(@PathVariable UUID id, @Valid @RequestBody SaveShiftPolicyRequest req) {
        return ResultResponseMapper.toResponse(shiftService.updatePolicy(id, req));
    }

    @GetMapping("/rotations")
    @RequiresPermission(PermissionsCatalog.Shifts.READ)
    public List<ShiftRotationDto> getRotations() {
        return rotationService.getRotations();
    }

    @PostMapping("/rotations")
    @RequiresPermission(PermissionsCatalog.Shifts.MANAGE)
    public ResponseEntity<ShiftRotationDto> createRotation(@Valid @RequestBody SaveShiftRotationRequest req) {
        return ResultResponseMapper.toCreated(rotationService.createRotation(req), r -> "/api/v1/shifts/rotations/" + r.id());
    }

    @PutMapping("/rotations/{id}")
    @RequiresPermission(PermissionsCatalog.Shifts.MANAGE)
    public ResponseEntity<ShiftRotationDto> updateRotation(@PathVariable UUID id, @Valid @RequestBody SaveShiftRotationRequest req) {
        return ResultResponseMapper.toResponse(rotationService.updateRotation(id, req));
    }

    @GetMapping("/assignments")
    @RequiresPermission(PermissionsCatalog.Shifts.READ)
    public List<ShiftAssignmentDto> getAssignments() {
        return assignmentService.getAssignments();
    }

    @PostMapping("/assignments")
    @RequiresPermission(PermissionsCatalog.Shifts.ASSIGN)
    public ResponseEntity<ShiftAssignmentDto> createAssignment(@Valid @RequestBody CreateShiftAssignmentRequest req) {
        return ResultResponseMapper.toCreated(assignmentService.createAssignment(req),
            a -> "/api/v1/shifts/assignments/" + a.level() + "/" + a.id());
    }

    @PostMapping("/assignments/{level}/{id}/end")
    @RequiresPermission(PermissionsCatalog.Shifts.ASSIGN)
    public ResponseEntity<ShiftAssignmentDto> endAssignment(
        @PathVariable ShiftAssignmentLevel level, @PathVariable UUID id, @Valid @RequestBody EndShiftAssignmentRequest req
    ) {
        return ResultResponseMapper.toResponse(assignmentService.endAssignment(level, id, req));
    }

    @GetMapping("/effective/{employeeId}")
    @RequiresPermission(PermissionsCatalog.Shifts.READ)
    public ResponseEntity<EffectiveEmployeeShiftDto> getEffective(
        @PathVariable UUID employeeId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ResultResponseMapper.toResponse(shiftService.getEffectiveShift(employeeId, date));
    }

    @GetMapping("/history")
    @RequiresPermission(PermissionsCatalog.Shifts.READ)
    public List<ShiftAssignmentHistoryDto> getHistory() {
        return shiftService.getHistory();
    }

    @GetMapping("/weekly-offs")
    @RequiresPermission(PermissionsCatalog.Shifts.READ)
    public List<WeeklyOffConfigDto> getWeeklyOffs() {
        return shiftService.getWeeklyOffs();
    }

    @PostMapping("/weekly-offs")
    @RequiresPermission(PermissionsCatalog.Shifts.MANAGE)
    public ResponseEntity<WeeklyOffConfigDto> saveWeeklyOff(@Valid @RequestBody SaveWeeklyOffRequest req) {
        return ResultResponseMapper.toResponse(shiftService.saveWeeklyOff(req));
    }
}
