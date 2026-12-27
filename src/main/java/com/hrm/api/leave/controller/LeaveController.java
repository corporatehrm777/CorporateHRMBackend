package com.hrm.api.leave.controller;

import com.hrm.api.leave.dto.LeaveDtos.AccrualRunResultDto;
import com.hrm.api.leave.dto.LeaveDtos.AdjustLeaveBalanceRequest;
import com.hrm.api.leave.dto.LeaveDtos.ApplyLeaveRequest;
import com.hrm.api.leave.dto.LeaveDtos.SaveLeavePolicyRequest;
import com.hrm.api.leave.dto.LeaveDtos.SaveLeaveTypeRequest;
import com.hrm.api.leave.dto.LeaveDtos.DecideLeaveRequest;
import com.hrm.api.leave.dto.LeaveDtos.LeaveApplicationDto;
import com.hrm.api.leave.dto.LeaveDtos.LeaveApprovalDto;
import com.hrm.api.leave.dto.LeaveDtos.LeaveBalanceDto;
import com.hrm.api.leave.dto.LeaveDtos.LeavePolicyDto;
import com.hrm.api.leave.dto.LeaveDtos.LeaveTransactionDto;
import com.hrm.api.leave.dto.LeaveDtos.LeaveTypeDto;
import com.hrm.api.leave.service.LeaveAccrualService;
import com.hrm.api.leave.service.LeaveApplicationService;
import com.hrm.api.leave.service.LeaveBalanceService;
import com.hrm.api.leave.service.LeavePolicyService;
import com.hrm.api.shared.security.PermissionsCatalog.Leave;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import com.hrm.api.shared.web.ResultResponseMapper;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/leave")
public class LeaveController {

    private final LeavePolicyService policies;
    private final LeaveBalanceService balances;
    private final LeaveApplicationService applications;
    private final LeaveAccrualService accrual;
    private final TenantClock clock;

    public LeaveController(LeavePolicyService policies, LeaveBalanceService balances, LeaveApplicationService applications,
                           LeaveAccrualService accrual, TenantClock clock) {
        this.policies = policies;
        this.balances = balances;
        this.applications = applications;
        this.accrual = accrual;
        this.clock = clock;
    }

    @GetMapping("/types")
    @RequiresPermission(Leave.READ_OWN)
    public List<LeaveTypeDto> getTypes() {
        return policies.getLeaveTypes();
    }

    @PostMapping("/types")
    @RequiresPermission(Leave.MANAGE_POLICIES)
    public ResponseEntity<LeaveTypeDto> createType(@Valid @RequestBody SaveLeaveTypeRequest req) {
        return ResultResponseMapper.toCreated(policies.createLeaveType(req), t -> "/api/v1/leave/types/" + t.id());
    }

    @PutMapping("/types/{id}")
    @RequiresPermission(Leave.MANAGE_POLICIES)
    public ResponseEntity<LeaveTypeDto> updateType(@PathVariable UUID id, @Valid @RequestBody SaveLeaveTypeRequest req) {
        return ResultResponseMapper.toResponse(policies.updateLeaveType(id, req));
    }

    @GetMapping("/policies")
    @RequiresPermission(Leave.READ_OWN)
    public List<LeavePolicyDto> getPolicies() {
        return policies.getPolicies();
    }

    @PostMapping("/policies")
    @RequiresPermission(Leave.MANAGE_POLICIES)
    public ResponseEntity<LeavePolicyDto> createPolicy(@Valid @RequestBody SaveLeavePolicyRequest req) {
        return ResultResponseMapper.toCreated(policies.createPolicy(req), p -> "/api/v1/leave/policies/" + p.id());
    }

    @PutMapping("/policies/{id}")
    @RequiresPermission(Leave.MANAGE_POLICIES)
    public ResponseEntity<LeavePolicyDto> updatePolicy(@PathVariable UUID id, @Valid @RequestBody SaveLeavePolicyRequest req) {
        return ResultResponseMapper.toResponse(policies.updatePolicy(id, req));
    }

    @PostMapping("/balances/adjustments")
    @RequiresPermission(Leave.MANAGE_POLICIES)
    public ResponseEntity<LeaveBalanceDto> adjustBalance(@Valid @RequestBody AdjustLeaveBalanceRequest req) {
        return ResultResponseMapper.toResponse(balances.adjust(req));
    }

    /** Runs accrual and carry-forward now (the daily job does the same automatically). */
    @PostMapping("/accruals/run")
    @RequiresPermission(Leave.MANAGE_POLICIES)
    public AccrualRunResultDto runAccrual(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOf
    ) {
        return accrual.runForCurrentTenant(asOf);
    }

    @GetMapping("/balances")
    @RequiresPermission(Leave.READ_OWN)
    public List<LeaveBalanceDto> getBalances(@RequestParam(required = false) Integer year) {
        return balances.getBalances(year != null ? year : clock.today(TenantContext.requireTenantId()).getYear());
    }

    @GetMapping("/applications")
    @RequiresPermission(Leave.READ_OWN)
    public List<LeaveApplicationDto> getApplications() {
        return applications.getApplications();
    }

    @PostMapping("/applications")
    @RequiresPermission(Leave.APPLY)
    public ResponseEntity<LeaveApplicationDto> applyLeave(@Valid @RequestBody ApplyLeaveRequest req) {
        return ResultResponseMapper.toCreated(applications.applyLeave(req), a -> "/api/v1/leave/applications/" + a.id());
    }

    @GetMapping("/applications/{id}/approvals")
    @RequiresPermission(Leave.READ_OWN)
    public ResponseEntity<List<LeaveApprovalDto>> getApprovals(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(applications.getApprovals(id));
    }

    @PostMapping("/applications/{id}/decide")
    @RequiresPermission({Leave.APPROVE_TEAM, Leave.APPROVE_HR})
    public ResponseEntity<LeaveApplicationDto> decideLeave(@PathVariable UUID id, @Valid @RequestBody DecideLeaveRequest req) {
        return ResultResponseMapper.toResponse(applications.decideLeave(id, req));
    }

    @PostMapping("/applications/{id}/cancel")
    @RequiresPermission({Leave.APPLY, Leave.APPROVE_HR})
    public ResponseEntity<LeaveApplicationDto> cancelLeave(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(applications.cancelLeave(id));
    }

    @GetMapping("/transactions")
    @RequiresPermission(Leave.READ_OWN)
    public List<LeaveTransactionDto> getTransactions() {
        return applications.getTransactions();
    }
}
