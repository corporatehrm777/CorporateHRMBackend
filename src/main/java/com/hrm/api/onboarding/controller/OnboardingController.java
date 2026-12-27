package com.hrm.api.onboarding.controller;

import com.hrm.api.employees.dto.EmployeeDtos.EmployeeDetailDto;
import com.hrm.api.employees.dto.EmployeeDtos.OffboardEmployeeRequest;
import com.hrm.api.employees.dto.EmployeeDtos.OnboardEmployeeRequest;
import com.hrm.api.employees.dto.EmployeeDtos.OnboardingResultDto;
import com.hrm.api.onboarding.service.OnboardingService;
import com.hrm.api.shared.security.PermissionsCatalog.Employees;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.web.ResultResponseMapper;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Joiner/leaver endpoints; kept under /employees for a stable public contract. */
@RestController
@RequestMapping("/api/v1/employees")
public class OnboardingController {

    private final OnboardingService onboarding;

    public OnboardingController(OnboardingService onboarding) {
        this.onboarding = onboarding;
    }

    @PostMapping("/onboard")
    @RequiresPermission(Employees.MANAGE_ONBOARDING)
    public ResponseEntity<OnboardingResultDto> onboard(@Valid @RequestBody OnboardEmployeeRequest req) {
        return ResultResponseMapper.toCreated(onboarding.onboard(req), r -> "/api/v1/employees/" + r.employee().id());
    }

    @PostMapping("/{id}/offboard")
    @RequiresPermission(Employees.MANAGE_ONBOARDING)
    public ResponseEntity<EmployeeDetailDto> offboard(@PathVariable UUID id, @Valid @RequestBody OffboardEmployeeRequest req) {
        return ResultResponseMapper.toResponse(onboarding.offboard(id, req));
    }
}
