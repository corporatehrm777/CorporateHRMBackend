package com.hrm.api.performance.controller;

import com.hrm.api.performance.dto.PerformanceDtos.GoalDto;
import com.hrm.api.performance.dto.PerformanceDtos.PerformanceReviewDto;
import com.hrm.api.performance.dto.PerformanceDtos.ReviewCycleDto;
import com.hrm.api.performance.dto.PerformanceDtos.SaveGoalRequest;
import com.hrm.api.performance.dto.PerformanceDtos.SaveReviewCycleRequest;
import com.hrm.api.performance.dto.PerformanceDtos.SubmitReviewRequest;
import com.hrm.api.performance.service.PerformanceService;
import com.hrm.api.shared.security.PermissionsCatalog.Performance;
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
@RequestMapping("/api/v1/performance")
public class PerformanceController {

    private final PerformanceService performance;

    public PerformanceController(PerformanceService performance) {
        this.performance = performance;
    }

    @GetMapping("/cycles")
    @RequiresPermission({Performance.OWN, Performance.TEAM, Performance.MANAGE})
    public List<ReviewCycleDto> getCycles() {
        return performance.getCycles();
    }

    @PostMapping("/cycles")
    @RequiresPermission(Performance.MANAGE)
    public ResponseEntity<ReviewCycleDto> createCycle(@Valid @RequestBody SaveReviewCycleRequest req) {
        return ResultResponseMapper.toCreated(performance.createCycle(req), c -> "/api/v1/performance/cycles/" + c.id());
    }

    @PutMapping("/cycles/{id}")
    @RequiresPermission(Performance.MANAGE)
    public ResponseEntity<ReviewCycleDto> updateCycle(@PathVariable UUID id, @Valid @RequestBody SaveReviewCycleRequest req) {
        return ResultResponseMapper.toResponse(performance.updateCycle(id, req));
    }

    @PostMapping("/cycles/{id}/launch")
    @RequiresPermission(Performance.MANAGE)
    public ResponseEntity<ReviewCycleDto> launchCycle(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(performance.launchCycle(id));
    }

    @PostMapping("/cycles/{id}/close")
    @RequiresPermission(Performance.MANAGE)
    public ResponseEntity<ReviewCycleDto> closeCycle(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(performance.closeCycle(id));
    }

    @GetMapping("/goals")
    @RequiresPermission({Performance.OWN, Performance.TEAM, Performance.MANAGE})
    public List<GoalDto> getGoals() {
        return performance.getGoals();
    }

    @PostMapping("/goals")
    @RequiresPermission({Performance.OWN, Performance.TEAM, Performance.MANAGE})
    public ResponseEntity<GoalDto> createGoal(@Valid @RequestBody SaveGoalRequest req) {
        return ResultResponseMapper.toCreated(performance.createGoal(req), g -> "/api/v1/performance/goals/" + g.id());
    }

    @PutMapping("/goals/{id}")
    @RequiresPermission({Performance.OWN, Performance.TEAM, Performance.MANAGE})
    public ResponseEntity<GoalDto> updateGoal(@PathVariable UUID id, @Valid @RequestBody SaveGoalRequest req) {
        return ResultResponseMapper.toResponse(performance.updateGoal(id, req));
    }

    @GetMapping("/reviews")
    @RequiresPermission({Performance.OWN, Performance.TEAM, Performance.MANAGE})
    public List<PerformanceReviewDto> getReviews(@RequestParam(required = false) UUID cycleId) {
        return performance.getReviews(cycleId);
    }

    @PostMapping("/reviews/{id}/self")
    @RequiresPermission(Performance.OWN)
    public ResponseEntity<PerformanceReviewDto> submitSelfReview(@PathVariable UUID id, @Valid @RequestBody SubmitReviewRequest req) {
        return ResultResponseMapper.toResponse(performance.submitSelfReview(id, req));
    }

    @PostMapping("/reviews/{id}/manager")
    @RequiresPermission({Performance.TEAM, Performance.MANAGE})
    public ResponseEntity<PerformanceReviewDto> submitManagerReview(@PathVariable UUID id, @Valid @RequestBody SubmitReviewRequest req) {
        return ResultResponseMapper.toResponse(performance.submitManagerReview(id, req));
    }
}
