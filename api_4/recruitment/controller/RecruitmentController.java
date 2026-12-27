package com.hrm.api.recruitment.controller;

import com.hrm.api.employees.dto.EmployeeDtos.OnboardEmployeeRequest;
import com.hrm.api.recruitment.dto.RecruitmentDtos.ApplicationStageChangeDto;
import com.hrm.api.recruitment.dto.RecruitmentDtos.CandidateDto;
import com.hrm.api.recruitment.dto.RecruitmentDtos.CreateJobApplicationRequest;
import com.hrm.api.recruitment.dto.RecruitmentDtos.InterviewDto;
import com.hrm.api.recruitment.dto.RecruitmentDtos.InterviewFeedbackRequest;
import com.hrm.api.recruitment.dto.RecruitmentDtos.JobApplicationDto;
import com.hrm.api.recruitment.dto.RecruitmentDtos.JobOpeningDto;
import com.hrm.api.recruitment.dto.RecruitmentDtos.MoveApplicationStageRequest;
import com.hrm.api.recruitment.dto.RecruitmentDtos.SaveCandidateRequest;
import com.hrm.api.recruitment.dto.RecruitmentDtos.SaveJobOpeningRequest;
import com.hrm.api.recruitment.dto.RecruitmentDtos.SaveOfferRequest;
import com.hrm.api.recruitment.dto.RecruitmentDtos.ScheduleInterviewRequest;
import com.hrm.api.recruitment.service.HiringPipelineService;
import com.hrm.api.recruitment.service.RecruitmentCatalogService;
import com.hrm.api.shared.security.PermissionsCatalog.Recruitment;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.storage.StoredFiles;
import com.hrm.api.shared.web.FileResponses;
import com.hrm.api.shared.web.ResultResponseMapper;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/recruitment")
public class RecruitmentController {

    private final RecruitmentCatalogService catalog;
    private final HiringPipelineService pipeline;

    public RecruitmentController(RecruitmentCatalogService catalog, HiringPipelineService pipeline) {
        this.catalog = catalog;
        this.pipeline = pipeline;
    }

    @GetMapping("/openings")
    @RequiresPermission(Recruitment.READ)
    public List<JobOpeningDto> getOpenings() {
        return catalog.getOpenings();
    }

    @PostMapping("/openings")
    @RequiresPermission(Recruitment.MANAGE)
    public ResponseEntity<JobOpeningDto> createOpening(@Valid @RequestBody SaveJobOpeningRequest req) {
        return ResultResponseMapper.toCreated(catalog.createOpening(req), o -> "/api/v1/recruitment/openings/" + o.id());
    }

    @PutMapping("/openings/{id}")
    @RequiresPermission(Recruitment.MANAGE)
    public ResponseEntity<JobOpeningDto> updateOpening(@PathVariable UUID id, @Valid @RequestBody SaveJobOpeningRequest req) {
        return ResultResponseMapper.toResponse(catalog.updateOpening(id, req));
    }

    @GetMapping("/candidates")
    @RequiresPermission(Recruitment.READ)
    public List<CandidateDto> getCandidates() {
        return catalog.getCandidates();
    }

    @PostMapping("/candidates")
    @RequiresPermission(Recruitment.MANAGE)
    public ResponseEntity<CandidateDto> createCandidate(@Valid @RequestBody SaveCandidateRequest req) {
        return ResultResponseMapper.toCreated(catalog.createCandidate(req), c -> "/api/v1/recruitment/candidates/" + c.id());
    }

    @PutMapping("/candidates/{id}")
    @RequiresPermission(Recruitment.MANAGE)
    public ResponseEntity<CandidateDto> updateCandidate(@PathVariable UUID id, @Valid @RequestBody SaveCandidateRequest req) {
        return ResultResponseMapper.toResponse(catalog.updateCandidate(id, req));
    }

    @PostMapping(value = "/candidates/{id}/resume", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequiresPermission(Recruitment.MANAGE)
    public ResponseEntity<CandidateDto> uploadResume(@PathVariable UUID id, @RequestPart("file") MultipartFile file) {
        return ResultResponseMapper.toResponse(catalog.uploadResume(id, file));
    }

    @GetMapping("/candidates/{id}/resume")
    @RequiresPermission(Recruitment.READ)
    public ResponseEntity<Resource> downloadResume(@PathVariable UUID id) {
        StoredFiles.DownloadedFile file = catalog.downloadResume(id).orElseThrow();
        return FileResponses.attachment(file.fileName(), file.contentType(), file.content());
    }

    @GetMapping("/applications")
    @RequiresPermission(Recruitment.READ)
    public List<JobApplicationDto> getApplications(@RequestParam(required = false) UUID openingId) {
        return pipeline.getApplications(openingId);
    }

    @PostMapping("/applications")
    @RequiresPermission(Recruitment.MANAGE)
    public ResponseEntity<JobApplicationDto> createApplication(@Valid @RequestBody CreateJobApplicationRequest req) {
        return ResultResponseMapper.toCreated(pipeline.createApplication(req), a -> "/api/v1/recruitment/applications/" + a.id());
    }

    @PostMapping("/applications/{id}/stage")
    @RequiresPermission(Recruitment.MANAGE)
    public ResponseEntity<JobApplicationDto> moveStage(@PathVariable UUID id, @Valid @RequestBody MoveApplicationStageRequest req) {
        return ResultResponseMapper.toResponse(pipeline.moveStage(id, req));
    }

    @PutMapping("/applications/{id}/offer")
    @RequiresPermission(Recruitment.MANAGE)
    public ResponseEntity<JobApplicationDto> saveOffer(@PathVariable UUID id, @Valid @RequestBody SaveOfferRequest req) {
        return ResultResponseMapper.toResponse(pipeline.saveOffer(id, req));
    }

    @PostMapping("/applications/{id}/hire")
    @RequiresPermission(Recruitment.MANAGE)
    public ResponseEntity<JobApplicationDto> hire(@PathVariable UUID id, @Valid @RequestBody OnboardEmployeeRequest req) {
        return ResultResponseMapper.toResponse(pipeline.hire(id, req));
    }

    @GetMapping("/applications/{id}/history")
    @RequiresPermission(Recruitment.READ)
    public ResponseEntity<List<ApplicationStageChangeDto>> getHistory(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(pipeline.getHistory(id));
    }

    @GetMapping("/interviews")
    @RequiresPermission({Recruitment.READ, Recruitment.INTERVIEW})
    public List<InterviewDto> getInterviews() {
        return pipeline.getInterviews();
    }

    @PostMapping("/interviews")
    @RequiresPermission(Recruitment.MANAGE)
    public ResponseEntity<InterviewDto> scheduleInterview(@Valid @RequestBody ScheduleInterviewRequest req) {
        return ResultResponseMapper.toCreated(pipeline.scheduleInterview(req), i -> "/api/v1/recruitment/interviews/" + i.id());
    }

    @PostMapping("/interviews/{id}/feedback")
    @RequiresPermission({Recruitment.MANAGE, Recruitment.INTERVIEW})
    public ResponseEntity<InterviewDto> recordFeedback(@PathVariable UUID id, @Valid @RequestBody InterviewFeedbackRequest req) {
        return ResultResponseMapper.toResponse(pipeline.recordFeedback(id, req));
    }
}
