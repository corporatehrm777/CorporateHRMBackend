package com.hrm.api.workforce.controller;

import com.hrm.api.shared.security.PermissionsCatalog.Workforce;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.web.ResultResponseMapper;
import com.hrm.api.workforce.dto.WorkforceDtos.HeadcountPlanDto;
import com.hrm.api.workforce.dto.WorkforceDtos.SaveHeadcountPlanRequest;
import com.hrm.api.workforce.dto.WorkforceDtos.WorkforceInsightsDto;
import com.hrm.api.workforce.service.WorkforceService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workforce")
public class WorkforceController {

    private final WorkforceService workforce;

    public WorkforceController(WorkforceService workforce) {
        this.workforce = workforce;
    }

    @GetMapping("/insights")
    @RequiresPermission({Workforce.READ, Workforce.MANAGE})
    public WorkforceInsightsDto getInsights(@RequestParam(required = false) Integer year) {
        return workforce.getInsights(year);
    }

    @GetMapping("/plans")
    @RequiresPermission({Workforce.READ, Workforce.MANAGE})
    public List<HeadcountPlanDto> getPlans(@RequestParam(required = false) Integer year) {
        return workforce.getPlans(year);
    }

    @PostMapping("/plans")
    @RequiresPermission(Workforce.MANAGE)
    public ResponseEntity<HeadcountPlanDto> createPlan(@Valid @RequestBody SaveHeadcountPlanRequest req) {
        return ResultResponseMapper.toCreated(workforce.savePlan(null, req), p -> "/api/v1/workforce/plans/" + p.id());
    }

    @PutMapping("/plans/{id}")
    @RequiresPermission(Workforce.MANAGE)
    public ResponseEntity<HeadcountPlanDto> updatePlan(@PathVariable UUID id, @Valid @RequestBody SaveHeadcountPlanRequest req) {
        return ResultResponseMapper.toResponse(workforce.savePlan(id, req));
    }

    @DeleteMapping("/plans/{id}")
    @RequiresPermission(Workforce.MANAGE)
    public ResponseEntity<Void> deletePlan(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(workforce.deletePlan(id));
    }
}
