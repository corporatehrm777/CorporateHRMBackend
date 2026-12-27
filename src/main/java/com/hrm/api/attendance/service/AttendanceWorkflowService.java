package com.hrm.api.attendance.service;

import com.hrm.api.attendance.domain.AttendanceAdjustment;
import com.hrm.api.attendance.domain.AttendanceEnums;
import com.hrm.api.attendance.domain.AttendanceEnums.RegularizationStatus;
import com.hrm.api.attendance.domain.AttendanceRecord;
import com.hrm.api.attendance.domain.AttendanceRegularizationRequest;
import com.hrm.api.attendance.dto.AttendanceDtos.AttendanceRecordDto;
import com.hrm.api.attendance.dto.AttendanceDtos.DirectCorrectAttendanceRequest;
import com.hrm.api.attendance.dto.AttendanceDtos.RegularizationRequestDto;
import com.hrm.api.attendance.dto.AttendanceDtos.ReviewRegularizationRequest;
import com.hrm.api.attendance.dto.AttendanceDtos.SubmitRegularizationRequest;
import com.hrm.api.attendance.repository.AttendanceAdjustmentRepository;
import com.hrm.api.attendance.repository.AttendanceDetailRepository;
import com.hrm.api.attendance.repository.AttendanceRecordRepository;
import com.hrm.api.attendance.repository.AttendanceRegularizationRequestRepository;
import com.hrm.api.communications.domain.CommunicationEnums.NotificationEventType;
import com.hrm.api.communications.service.NotificationService;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeSummary;
import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.organization.service.OrganizationDirectory;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.PermissionsCatalog.Attendance;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import com.hrm.api.shared.storage.StoredFiles;
import com.hrm.api.shared.storage.StoredFiles.DownloadedFile;
import com.hrm.api.shared.storage.StoredFiles.StoredFile;
import com.hrm.api.tenants.service.TenantQueryService;
import org.springframework.web.multipart.MultipartFile;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Human-in-the-loop attendance changes: employee regularization requests (manager -> HR review)
 * and HR direct corrections. Every change writes an adjustment row; raw punches are never mutated.
 */
@Service
public class AttendanceWorkflowService {

    private final AttendanceRecordRepository recordRepository;
    private final AttendanceDetailRepository detailRepository;
    private final AttendanceRegularizationRequestRepository regularizationRepository;
    private final AttendanceAdjustmentRepository adjustmentRepository;
    private final EmployeeDirectory employees;
    private final OrganizationDirectory organization;
    private final TenantQueryService tenants;
    private final NotificationService notifications;
    private final AuditService auditService;
    private final TenantClock clock;
    private final StoredFiles files;

    public AttendanceWorkflowService(
        AttendanceRecordRepository recordRepository,
        AttendanceDetailRepository detailRepository,
        AttendanceRegularizationRequestRepository regularizationRepository,
        AttendanceAdjustmentRepository adjustmentRepository,
        EmployeeDirectory employees,
        OrganizationDirectory organization,
        TenantQueryService tenants,
        NotificationService notifications,
        AuditService auditService,
        TenantClock clock,
        StoredFiles files
    ) {
        this.recordRepository = recordRepository;
        this.detailRepository = detailRepository;
        this.regularizationRepository = regularizationRepository;
        this.adjustmentRepository = adjustmentRepository;
        this.employees = employees;
        this.organization = organization;
        this.tenants = tenants;
        this.notifications = notifications;
        this.auditService = auditService;
        this.clock = clock;
        this.files = files;
    }

    @Transactional
    public Result<RegularizationRequestDto> submitRegularization(SubmitRegularizationRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        UUID employeeId = CurrentUser.getEmployeeIdOrNull();
        if (employeeId == null) {
            return Result.failure(DomainError.forbidden("ATT-004", "Employee profile required to request regularization."));
        }
        if (req.requestedOutUtc().isBefore(req.requestedInUtc())) {
            return Result.failure(DomainError.validation("ATT-005", "Requested OUT time cannot precede IN time."));
        }
        if (req.attendanceDate().isAfter(clock.today(tenantId))) {
            return Result.failure(DomainError.validation("ATT-013", "Future dates cannot be regularized."));
        }
        EmployeeSummary employee = employees.find(tenantId, employeeId).orElse(null);
        AttendanceRecord existing = recordRepository.findByTenantIdAndEmployeeIdAndAttendanceDate(tenantId, employeeId, req.attendanceDate()).orElse(null);

        AttendanceRegularizationRequest rr = new AttendanceRegularizationRequest();
        rr.setTenantId(tenantId);
        rr.setEmployeeId(employeeId);
        rr.setAttendanceRecordId(existing != null ? existing.getId() : null);
        rr.setAttendanceDate(req.attendanceDate());
        rr.setExistingFirstInUtc(existing != null ? existing.getFirstPunchInUtc() : null);
        rr.setExistingLastOutUtc(existing != null ? existing.getLastPunchOutUtc() : null);
        rr.setRequestedInUtc(req.requestedInUtc());
        rr.setRequestedOutUtc(req.requestedOutUtc());
        rr.setRequestedStatus(req.requestedStatus() != null ? req.requestedStatus() : AttendanceEnums.AttendanceStatus.Present);
        rr.setReason(req.reason().trim());
        rr.setSupportingDocumentName(req.supportingDocumentName());
        rr.setStatus(RegularizationStatus.Pending);
        regularizationRepository.save(rr);
        String name = employee != null ? employee.fullName() : "An employee";
        String summary = name + " requested attendance regularization for " + req.attendanceDate() + ".";
        if (employee != null && employee.reportingManagerId() != null) {
            notifications.notifyEmployee(tenantId, employee.reportingManagerId(), NotificationEventType.RegularizationSubmitted,
                "Regularization review required: " + name, summary, "AttendanceRegularization", rr.getId().toString());
        } else {
            notifications.notifyPermissionHolders(tenantId, Attendance.APPROVE_HR_REGULARIZATION, NotificationEventType.RegularizationSubmitted,
                "Regularization review required: " + name, summary, "AttendanceRegularization", rr.getId().toString());
        }
        auditService.record(tenantId, "AttendanceRegularization", rr.getId(), "Submit", null, req.attendanceDate());
        return Result.success(AttendanceMapper.toRegularizationDto(rr, employee));
    }

    @Transactional
    public Result<RegularizationRequestDto> reviewRegularization(UUID id, ReviewRegularizationRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        AttendanceRegularizationRequest rr = regularizationRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (rr == null) {
            return Result.failure(DomainError.notFound("ATT-006", "Regularization request not found."));
        }
        UUID me = CurrentUser.getEmployeeIdOrNull();
        if (rr.getEmployeeId().equals(me)) {
            return Result.failure(DomainError.forbidden("ATT-007", "Cannot review your own regularization request."));
        }
        if (rr.getStatus() != RegularizationStatus.Pending && rr.getStatus() != RegularizationStatus.ManagerApproved) {
            return Result.failure(DomainError.validation("ATT-014", "Regularization request is already closed."));
        }
        boolean isHr = CurrentUser.hasPermission(Attendance.APPROVE_HR_REGULARIZATION);
        boolean isApplicantsManager = CurrentUser.hasPermission(Attendance.REVIEW_TEAM_REGULARIZATION)
            && employees.isDirectReport(tenantId, me, rr.getEmployeeId());
        if (!isHr && !isApplicantsManager) {
            return Result.failure(DomainError.forbidden("ATT-015", "Only the employee's reporting manager or HR can review this request."));
        }
        if (rr.getStatus() == RegularizationStatus.ManagerApproved && !isHr) {
            return Result.failure(DomainError.forbidden("ATT-008", "HR approval required for final regularization."));
        }

        UUID reviewer = CurrentUser.getUserIdOrNull();
        Instant now = clock.now();
        RegularizationStatus previous = rr.getStatus();
        rr.setReviewerComment(req.comment());
        if (!req.approve()) {
            rr.setStatus(RegularizationStatus.Rejected);
            if (isHr) {
                rr.setHrReviewerId(reviewer);
                rr.setHrReviewedAtUtc(now);
            } else {
                rr.setManagerReviewerId(reviewer);
                rr.setManagerReviewedAtUtc(now);
            }
        } else if (previous == RegularizationStatus.Pending && !isHr
            && tenants.settingsFor(tenantId).requireHrApprovalForRegularization()) {
            rr.setManagerReviewerId(reviewer);
            rr.setManagerReviewedAtUtc(now);
            rr.setStatus(RegularizationStatus.ManagerApproved);
            notifications.notifyPermissionHolders(tenantId, Attendance.APPROVE_HR_REGULARIZATION, NotificationEventType.RegularizationSubmitted,
                "Regularization awaiting HR approval", "A manager approved the regularization for " + rr.getAttendanceDate() + ".",
                "AttendanceRegularization", rr.getId().toString());
        } else {
            if (previous == RegularizationStatus.Pending) {
                rr.setManagerReviewerId(reviewer);
                rr.setManagerReviewedAtUtc(now);
            }
            rr.setHrReviewerId(reviewer);
            rr.setHrReviewedAtUtc(now);
            rr.setStatus(RegularizationStatus.Approved);
            applyApprovedRegularization(tenantId, rr, reviewer);
        }
        notifications.notifyEmployee(tenantId, rr.getEmployeeId(), NotificationEventType.RegularizationReviewed, "Regularization " + rr.getStatus(),
            "Your attendance regularization for " + rr.getAttendanceDate() + " is now " + rr.getStatus() + ".",
            "AttendanceRegularization", rr.getId().toString());
        auditService.record(tenantId, "AttendanceRegularization", rr.getId(), req.approve() ? "Approve" : "Reject", previous, rr.getStatus());
        return Result.success(AttendanceMapper.toRegularizationDto(rr, employees.find(tenantId, rr.getEmployeeId()).orElse(null)));
    }

    /** The requesting employee withdraws a request that has not been decided yet (status Cancelled). */
    @Transactional
    public Result<RegularizationRequestDto> cancelRegularization(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        AttendanceRegularizationRequest rr = regularizationRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (rr == null) {
            return Result.failure(DomainError.notFound("ATT-006", "Regularization request not found."));
        }
        if (!rr.getEmployeeId().equals(CurrentUser.getEmployeeIdOrNull())) {
            return Result.failure(DomainError.forbidden("ATT-018", "Only the requesting employee can cancel this request."));
        }
        if (rr.getStatus() != RegularizationStatus.Pending && rr.getStatus() != RegularizationStatus.ManagerApproved) {
            return Result.failure(DomainError.validation("ATT-014", "Regularization request is already closed."));
        }
        RegularizationStatus previous = rr.getStatus();
        rr.setStatus(RegularizationStatus.Cancelled);
        auditService.record(tenantId, "AttendanceRegularization", id, "Cancel", previous, rr.getStatus());
        return Result.success(AttendanceMapper.toRegularizationDto(rr, employees.find(tenantId, rr.getEmployeeId()).orElse(null)));
    }

    /** Attaches the supporting document of an open request (SRS 5.11); only the requester may upload. */
    @Transactional
    public Result<RegularizationRequestDto> attachDocument(UUID id, MultipartFile file) {
        UUID tenantId = TenantContext.requireTenantId();
        AttendanceRegularizationRequest rr = regularizationRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (rr == null) {
            return Result.failure(DomainError.notFound("ATT-006", "Regularization request not found."));
        }
        if (!rr.getEmployeeId().equals(CurrentUser.getEmployeeIdOrNull())) {
            return Result.failure(DomainError.forbidden("ATT-019", "Only the requesting employee can attach documents."));
        }
        if (rr.getStatus() != RegularizationStatus.Pending) {
            return Result.failure(DomainError.validation("ATT-020", "Documents can only be attached while the request is pending."));
        }
        Result<StoredFile> stored = files.store(tenantId + "/regularizations/" + id, file,
            DomainError.external("ATT-021", "Failed to store the supporting document."));
        if (stored.isFailure()) {
            return stored.propagateFailure();
        }
        rr.setSupportingDocumentStorageKey(stored.getValue().storageKey());
        rr.setSupportingDocumentName(stored.getValue().fileName());
        rr.setSupportingDocumentContentType(stored.getValue().contentType());
        auditService.record(tenantId, "AttendanceRegularization", id, "AttachDocument", null, stored.getValue().fileName());
        return Result.success(AttendanceMapper.toRegularizationDto(rr, employees.find(tenantId, rr.getEmployeeId()).orElse(null)));
    }

    /** Requester, the requester's manager and HR reviewers may download the supporting document. */
    @Transactional(readOnly = true)
    public Result<DownloadedFile> downloadDocument(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        AttendanceRegularizationRequest rr = regularizationRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (rr == null || rr.getSupportingDocumentStorageKey() == null) {
            return Result.failure(DomainError.notFound("ATT-022", "Supporting document not found."));
        }
        UUID me = CurrentUser.getEmployeeIdOrNull();
        boolean allowed = rr.getEmployeeId().equals(me)
            || CurrentUser.hasPermission(Attendance.APPROVE_HR_REGULARIZATION)
            || (CurrentUser.hasPermission(Attendance.REVIEW_TEAM_REGULARIZATION) && employees.isDirectReport(tenantId, me, rr.getEmployeeId()));
        if (!allowed) {
            return Result.failure(DomainError.forbidden("ATT-023", "Access to this document is restricted."));
        }
        return files.open(rr.getSupportingDocumentName(), rr.getSupportingDocumentContentType(), rr.getSupportingDocumentStorageKey(),
            DomainError.notFound("ATT-022", "Supporting document file is missing."));
    }

    @Transactional
    public Result<AttendanceRecordDto> directCorrect(UUID recordId, DirectCorrectAttendanceRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        AttendanceRecord rec = recordRepository.findByIdAndTenantId(recordId, tenantId).orElse(null);
        if (rec == null) {
            return Result.failure(DomainError.notFound("ATT-003", "Attendance record not found."));
        }
        if (req.correctedFirstInUtc() != null && req.correctedLastOutUtc() != null && req.correctedLastOutUtc().isBefore(req.correctedFirstInUtc())) {
            return Result.failure(DomainError.validation("ATT-005", "Corrected OUT time cannot precede IN time."));
        }
        AttendanceEnums.AttendanceStatus originalStatus = rec.getStatus();
        String reason = req.reason() != null && !req.reason().isBlank() ? req.reason().trim() : "Manual correction";
        writeAdjustment(tenantId, rec, null, req.correctedFirstInUtc(), req.correctedLastOutUtc(), req.correctedStatus(), reason);

        rec.setFirstPunchInUtc(req.correctedFirstInUtc());
        rec.setLastPunchOutUtc(req.correctedLastOutUtc());
        rec.setStatus(req.correctedStatus());
        if (req.correctedFirstInUtc() != null && req.correctedLastOutUtc() != null) {
            int minutes = (int) Duration.between(req.correctedFirstInUtc(), req.correctedLastOutUtc()).toMinutes();
            rec.setGrossMinutes(minutes);
            rec.setNetWorkingMinutes(Math.max(0, minutes - rec.getBreakMinutes()));
            rec.setHasMissingPunch(false);
        }
        if (req.finalizeRecord()) {
            rec.setFinalized(true);
            rec.setFinalizedAtUtc(clock.now());
        }
        rec.setExceptionNotes("Corrected: " + reason);
        auditService.record(tenantId, "AttendanceRecord", rec.getId(), "Correct", originalStatus, rec.getStatus());
        return Result.success(AttendanceMapper.toRecordDto(rec, employees.find(tenantId, rec.getEmployeeId()).orElse(null),
            organization.departmentNames(tenantId), organization.branchNames(tenantId),
            detailRepository.findAllByAttendanceRecordIdOrderBySequenceOrderAsc(rec.getId())));
    }

    private void applyApprovedRegularization(UUID tenantId, AttendanceRegularizationRequest rr, UUID approverId) {
        AttendanceRecord rec = recordRepository.findByTenantIdAndEmployeeIdAndAttendanceDate(tenantId, rr.getEmployeeId(), rr.getAttendanceDate())
            .orElseGet(() -> {
                AttendanceRecord fresh = new AttendanceRecord();
                fresh.setTenantId(tenantId);
                fresh.setEmployeeId(rr.getEmployeeId());
                fresh.setAttendanceDate(rr.getAttendanceDate());
                return fresh;
            });
        writeAdjustment(tenantId, rec, rr.getId(), rr.getRequestedInUtc(), rr.getRequestedOutUtc(), rr.getRequestedStatus(),
            "Approved regularization: " + rr.getReason());
        int minutes = (int) Math.max(0, Duration.between(rr.getRequestedInUtc(), rr.getRequestedOutUtc()).toMinutes());
        rec.setFirstPunchInUtc(rr.getRequestedInUtc());
        rec.setLastPunchOutUtc(rr.getRequestedOutUtc());
        rec.setGrossMinutes(minutes);
        rec.setNetWorkingMinutes(Math.max(0, minutes - rec.getBreakMinutes()));
        rec.setStatus(rr.getRequestedStatus());
        rec.setHasMissingPunch(false);
        rec.setHasInvalidSequence(false);
        rec.setFinalized(true);
        rec.setFinalizedAtUtc(clock.now());
        rec.setExceptionNotes("Regularized");
        recordRepository.save(rec);
        rr.setAttendanceRecordId(rec.getId());
    }

    private void writeAdjustment(UUID tenantId, AttendanceRecord rec, UUID regularizationId, Instant correctedIn, Instant correctedOut,
                                 AttendanceEnums.AttendanceStatus correctedStatus, String reason) {
        AttendanceAdjustment adj = new AttendanceAdjustment();
        adj.setTenantId(tenantId);
        adj.setAttendanceRecordId(rec.getId());
        adj.setRegularizationRequestId(regularizationId);
        adj.setOriginalFirstInUtc(rec.getFirstPunchInUtc());
        adj.setOriginalLastOutUtc(rec.getLastPunchOutUtc());
        adj.setOriginalStatus(rec.getStatus());
        adj.setCorrectedFirstInUtc(correctedIn);
        adj.setCorrectedLastOutUtc(correctedOut);
        adj.setCorrectedStatus(correctedStatus);
        adj.setAdjustedByUserId(CurrentUser.getUserIdOrNull());
        adj.setAdjustmentReason(reason);
        adj.setApprovedAtUtc(clock.now());
        adjustmentRepository.save(adj);
    }
}
