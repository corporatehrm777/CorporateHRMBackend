package com.hrm.api.training.controller;

import com.hrm.api.shared.security.PermissionsCatalog.Training;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.web.ResultResponseMapper;
import com.hrm.api.training.dto.TrainingDtos.EnrollRequest;
import com.hrm.api.training.dto.TrainingDtos.SaveTrainingCourseRequest;
import com.hrm.api.training.dto.TrainingDtos.SaveTrainingSessionRequest;
import com.hrm.api.training.dto.TrainingDtos.TrainingCourseDto;
import com.hrm.api.training.dto.TrainingDtos.TrainingEnrollmentDto;
import com.hrm.api.training.dto.TrainingDtos.TrainingSessionDto;
import com.hrm.api.training.dto.TrainingDtos.UpdateEnrollmentRequest;
import com.hrm.api.training.service.TrainingService;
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
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/training")
public class TrainingController {

    private final TrainingService training;

    public TrainingController(TrainingService training) {
        this.training = training;
    }

    @GetMapping("/courses")
    @RequiresPermission({Training.READ, Training.MANAGE})
    public List<TrainingCourseDto> getCourses() {
        return training.getCourses();
    }

    @PostMapping("/courses")
    @RequiresPermission(Training.MANAGE)
    public ResponseEntity<TrainingCourseDto> createCourse(@Valid @RequestBody SaveTrainingCourseRequest req) {
        return ResultResponseMapper.toCreated(training.saveCourse(null, req), c -> "/api/v1/training/courses/" + c.id());
    }

    @PutMapping("/courses/{id}")
    @RequiresPermission(Training.MANAGE)
    public ResponseEntity<TrainingCourseDto> updateCourse(@PathVariable UUID id, @Valid @RequestBody SaveTrainingCourseRequest req) {
        return ResultResponseMapper.toResponse(training.saveCourse(id, req));
    }

    @GetMapping("/sessions")
    @RequiresPermission({Training.READ, Training.MANAGE})
    public List<TrainingSessionDto> getSessions() {
        return training.getSessions();
    }

    @PostMapping("/sessions")
    @RequiresPermission(Training.MANAGE)
    public ResponseEntity<TrainingSessionDto> createSession(@Valid @RequestBody SaveTrainingSessionRequest req) {
        return ResultResponseMapper.toCreated(training.saveSession(null, req), s -> "/api/v1/training/sessions/" + s.id());
    }

    @PutMapping("/sessions/{id}")
    @RequiresPermission(Training.MANAGE)
    public ResponseEntity<TrainingSessionDto> updateSession(@PathVariable UUID id, @Valid @RequestBody SaveTrainingSessionRequest req) {
        return ResultResponseMapper.toResponse(training.saveSession(id, req));
    }

    @PostMapping("/sessions/{id}/enroll")
    @RequiresPermission({Training.READ, Training.MANAGE})
    public ResponseEntity<List<TrainingEnrollmentDto>> enroll(@PathVariable UUID id, @Valid @RequestBody EnrollRequest req) {
        return ResultResponseMapper.toResponse(training.enroll(id, req));
    }

    @GetMapping("/sessions/{id}/enrollments")
    @RequiresPermission(Training.MANAGE)
    public ResponseEntity<List<TrainingEnrollmentDto>> getSessionEnrollments(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(training.getSessionEnrollments(id));
    }

    @GetMapping("/enrollments/mine")
    @RequiresPermission(Training.READ)
    public List<TrainingEnrollmentDto> getMyEnrollments() {
        return training.getMyEnrollments();
    }

    @PostMapping("/enrollments/{id}/cancel")
    @RequiresPermission({Training.READ, Training.MANAGE})
    public ResponseEntity<TrainingEnrollmentDto> cancelEnrollment(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(training.cancelEnrollment(id));
    }

    @PutMapping("/enrollments/{id}")
    @RequiresPermission(Training.MANAGE)
    public ResponseEntity<TrainingEnrollmentDto> updateEnrollment(@PathVariable UUID id, @Valid @RequestBody UpdateEnrollmentRequest req) {
        return ResultResponseMapper.toResponse(training.updateEnrollment(id, req));
    }
}
