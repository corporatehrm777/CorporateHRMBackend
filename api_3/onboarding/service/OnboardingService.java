package com.hrm.api.onboarding.service;

import com.hrm.api.accesscontrol.dto.AccessControlDtos.NewUserAccount;
import com.hrm.api.accesscontrol.dto.AccessControlDtos.UserAccountDto;
import com.hrm.api.accesscontrol.service.UserAccountService;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeDetailDto;
import com.hrm.api.employees.dto.EmployeeDtos.OffboardEmployeeRequest;
import com.hrm.api.employees.dto.EmployeeDtos.OnboardEmployeeRequest;
import com.hrm.api.employees.dto.EmployeeDtos.OnboardingResultDto;
import com.hrm.api.employees.service.EmployeeCommandService;
import com.hrm.api.leave.service.LeaveBalanceService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shifts.domain.ShiftEnums;
import com.hrm.api.shifts.dto.ShiftDtos.CreateShiftAssignmentRequest;
import com.hrm.api.shifts.service.ShiftAssignmentService;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Joiner / leaver orchestration across modules (employee record, login account, shift, leave
 * balances). Lives in its own module so employees, shifts, leave and access control stay acyclic.
 * The whole onboarding is one transaction: a failed step throws DomainException (via orElseThrow) and rolls everything back.
 */
@Service
public class OnboardingService {

    private final EmployeeCommandService employees;
    private final UserAccountService accounts;
    private final ShiftAssignmentService shifts;
    private final LeaveBalanceService leaveBalances;

    public OnboardingService(EmployeeCommandService employees, UserAccountService accounts, ShiftAssignmentService shifts, LeaveBalanceService leaveBalances) {
        this.employees = employees;
        this.accounts = accounts;
        this.shifts = shifts;
        this.leaveBalances = leaveBalances;
    }

    @Transactional
    public Result<OnboardingResultDto> onboard(OnboardEmployeeRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        if (req.createLoginAccount() && (req.initialPassword() == null || req.initialPassword().isBlank())) {
            return Result.failure(DomainError.validation("ONB-001", "An initial password is required when creating a login account."));
        }
        if (req.createLoginAccount() && accounts.emailExists(req.employee().workEmail())) {
            return Result.failure(DomainError.conflict("ONB-002", "A login account already exists for " + req.employee().workEmail() + "."));
        }
        EmployeeDetailDto employee = employees.createEmployee(req.employee()).orElseThrow();

        boolean shiftAssigned = false;
        if (req.individualShiftId() != null) {
            shifts.createAssignment(new CreateShiftAssignmentRequest(ShiftEnums.ShiftAssignmentLevel.Employee, employee.id(),
                req.individualShiftId(), null, null, req.shiftEffectiveFrom() != null ? req.shiftEffectiveFrom() : employee.joiningDate(), null))
                .orElseThrow();
            shiftAssigned = true;
        }

        UUID userId = null;
        if (req.createLoginAccount()) {
            UserAccountDto account = accounts.createAccount(new NewUserAccount(tenantId, employee.id(), employee.workEmail(),
                employee.fullName(), req.initialPassword(), req.roleIds() == null ? List.of() : req.roleIds(), true)).orElseThrow();
            userId = account.id();
        }

        int balances = req.initializeLeaveBalances()
            ? leaveBalances.provisionDefaultBalances(tenantId, employee.id(), employee.joiningDate().getYear())
            : 0;
        return Result.success(new OnboardingResultDto(employee, userId, shiftAssigned, balances));
    }

    @Transactional
    public Result<EmployeeDetailDto> offboard(UUID employeeId, OffboardEmployeeRequest req) {
        Result<EmployeeDetailDto> result = employees.offboard(employeeId, req);
        if (result.isSuccess() && req.disableLoginAccess()) {
            accounts.deactivateAccountsForEmployee(TenantContext.requireTenantId(), employeeId);
        }
        return result;
    }
}
