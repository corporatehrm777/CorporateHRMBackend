package com.hrm.api.attendance.controller;

import com.hrm.api.shared.persistence.ConcurrencyRetry;
import com.hrm.api.attendance.domain.AttendanceEnums;
import com.hrm.api.attendance.dto.AttendanceDtos.AttendanceAdjustmentDto;
import com.hrm.api.attendance.dto.AttendanceDtos.AttendanceRecordDto;
import com.hrm.api.attendance.dto.AttendanceDtos.DirectCorrectAttendanceRequest;
import com.hrm.api.attendance.dto.AttendanceDtos.FinalizeAttendanceRequest;
import com.hrm.api.attendance.dto.AttendanceDtos.FinalizeAttendanceResultDto;
import com.hrm.api.attendance.dto.AttendanceDtos.ProcessAttendanceRequest;
import com.hrm.api.attendance.dto.AttendanceDtos.ProcessAttendanceResultDto;
import com.hrm.api.attendance.dto.AttendanceDtos.RawPunchLogDto;
import com.hrm.api.attendance.dto.AttendanceDtos.RegularizationRequestDto;
import com.hrm.api.attendance.dto.AttendanceDtos.ReviewRegularizationRequest;
import com.hrm.api.attendance.dto.AttendanceDtos.SubmitPunchRequest;
import com.hrm.api.attendance.dto.AttendanceDtos.SubmitRegularizationRequest;
import com.hrm.api.attendance.service.AttendanceProcessingService;
import com.hrm.api.attendance.service.AttendanceQueryService;
import com.hrm.api.attendance.service.AttendanceWorkflowService;
import com.hrm.api.attendance.service.PunchService;
import com.hrm.api.shared.security.PermissionsCatalog.Attendance;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.storage.StoredFiles;
import com.hrm.api.shared.web.FileResponses;
import com.hrm.api.shared.web.PagedResult;
import com.hrm.api.shared.web.ResultResponseMapper;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/attendance")
public class AttendanceController {

    private final AttendanceQueryService queries;
    private final PunchService punches;
    private final AttendanceProcessingService processing;
    private final AttendanceWorkflowService workflow;
    private final ConcurrencyRetry retry;

    public AttendanceController(AttendanceQueryService queries, PunchService punches, AttendanceProcessingService processing,
                                AttendanceWorkflowService workflow, ConcurrencyRetry retry) {
        this.queries = queries;
        this.punches = punches;
        this.processing = processing;
        this.workflow = workflow;
        this.retry = retry;
    }

    @GetMapping("/records")
    @RequiresPermission({Attendance.READ_OWN, Attendance.READ_TEAM, Attendance.READ_ALL})
    public PagedResult<AttendanceRecordDto> getRecords(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) UUID employeeId,
        @RequestParam(required = false) UUID branchId,
        @RequestParam(required = false) AttendanceEnums.AttendanceStatus status,
        @RequestParam(defaultValue = "1") int page,
        @RequestParam(required = false) Integer pageSize
    ) {
        return queries.getRecords(fromDate, toDate, employeeId, branchId, status, page, pageSize);
    }

    @GetMapping("/raw-punches")
    @RequiresPermission({Attendance.READ_OWN, Attendance.READ_TEAM, Attendance.READ_ALL})
    public List<RawPunchLogDto> getRawPunches(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return queries.getRawPunches(fromDate, toDate);
    }

    @PostMapping("/punches")
    @RequiresPermission({Attendance.READ_OWN, Attendance.CORRECT})
    public ResponseEntity<RawPunchLogDto> submitPunch(@Valid @RequestBody SubmitPunchRequest req) {
        return ResultResponseMapper.toCreated(punches.recordPunch(req), p -> "/api/v1/attendance/raw-punches/" + p.id());
    }

    @PostMapping("/process")
    @RequiresPermission({Attendance.CORRECT, Attendance.RECALCULATE})
    public ResponseEntity<ProcessAttendanceResultDto> process(@Valid @RequestBody ProcessAttendanceRequest req) {
        return ResultResponseMapper.toResponse(retry.run("Attendance processing", () -> processing.processAttendance(req)));
    }

    @PostMapping("/finalize")
    @RequiresPermission(Attendance.FINALIZE)
    public ResponseEntity<FinalizeAttendanceResultDto> finalizePeriod(@Valid @RequestBody FinalizeAttendanceRequest req) {
        return ResultResponseMapper.toResponse(retry.run("Attendance finalization", () -> processing.finalizePeriod(req)));
    }

    @PostMapping("/records/{id}/correct")
    @RequiresPermission(Attendance.CORRECT)
    public ResponseEntity<AttendanceRecordDto> correct(@PathVariable UUID id, @Valid @RequestBody DirectCorrectAttendanceRequest req) {
        return ResultResponseMapper.toResponse(workflow.directCorrect(id, req));
    }

    @GetMapping("/records/{id}/adjustments")
    @RequiresPermission({Attendance.READ_OWN, Attendance.READ_TEAM, Attendance.READ_ALL})
    public ResponseEntity<List<AttendanceAdjustmentDto>> getAdjustments(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(queries.getAdjustments(id));
    }

    @GetMapping("/regularizations")
    @RequiresPermission({Attendance.READ_OWN, Attendance.READ_TEAM, Attendance.READ_ALL})
    public List<RegularizationRequestDto> getRegularizations() {
        return queries.getRegularizations();
    }

    @PostMapping("/regularizations")
    @RequiresPermission(Attendance.REQUEST_REGULARIZATION)
    public ResponseEntity<RegularizationRequestDto> submitRegularization(@Valid @RequestBody SubmitRegularizationRequest req) {
        return ResultResponseMapper.toCreated(workflow.submitRegularization(req), r -> "/api/v1/attendance/regularizations/" + r.id());
    }

    @PostMapping("/regularizations/{id}/review")
    @RequiresPermission({Attendance.REVIEW_TEAM_REGULARIZATION, Attendance.APPROVE_HR_REGULARIZATION})
    public ResponseEntity<RegularizationRequestDto> review(@PathVariable UUID id, @Valid @RequestBody ReviewRegularizationRequest req) {
        return ResultResponseMapper.toResponse(workflow.reviewRegularization(id, req));
    }

    @PostMapping("/regularizations/{id}/cancel")
    @RequiresPermission(Attendance.REQUEST_REGULARIZATION)
    public ResponseEntity<RegularizationRequestDto> cancelRegularization(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(workflow.cancelRegularization(id));
    }

    @PostMapping(value = "/regularizations/{id}/document", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequiresPermission(Attendance.REQUEST_REGULARIZATION)
    public ResponseEntity<RegularizationRequestDto> attachDocument(@PathVariable UUID id, @RequestPart("file") MultipartFile file) {
        return ResultResponseMapper.toResponse(workflow.attachDocument(id, file));
    }

    @GetMapping("/regularizations/{id}/document")
    @RequiresPermission({Attendance.READ_OWN, Attendance.REVIEW_TEAM_REGULARIZATION, Attendance.APPROVE_HR_REGULARIZATION})
    public ResponseEntity<Resource> downloadDocument(@PathVariable UUID id) {
        StoredFiles.DownloadedFile doc = workflow.downloadDocument(id).orElseThrow();
        return FileResponses.attachment(doc.fileName(), doc.contentType(), doc.content());
    }
}
