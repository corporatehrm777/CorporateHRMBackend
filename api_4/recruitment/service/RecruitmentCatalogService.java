package com.hrm.api.recruitment.service;

import com.hrm.api.employees.service.EmployeeDirectory;
import com.hrm.api.organization.service.OrganizationDirectory;
import com.hrm.api.recruitment.domain.Candidate;
import com.hrm.api.recruitment.domain.JobOpening;
import com.hrm.api.recruitment.domain.RecruitmentEnums.ApplicationStage;
import com.hrm.api.recruitment.dto.RecruitmentDtos.CandidateDto;
import com.hrm.api.recruitment.dto.RecruitmentDtos.JobOpeningDto;
import com.hrm.api.recruitment.dto.RecruitmentDtos.SaveCandidateRequest;
import com.hrm.api.recruitment.dto.RecruitmentDtos.SaveJobOpeningRequest;
import com.hrm.api.recruitment.repository.CandidateRepository;
import com.hrm.api.recruitment.repository.JobApplicationRepository;
import com.hrm.api.recruitment.repository.JobOpeningRepository;
import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.persistence.IdCount;
import com.hrm.api.shared.storage.StoredFiles;
import com.hrm.api.shared.storage.StoredFiles.DownloadedFile;
import com.hrm.api.shared.storage.StoredFiles.StoredFile;
import com.hrm.api.shared.tenancy.TenantContext;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Job openings (requisitions) and the candidate pool, including resumes. */
@Service
public class RecruitmentCatalogService {

    private final JobOpeningRepository openingRepository;
    private final CandidateRepository candidateRepository;
    private final JobApplicationRepository applicationRepository;
    private final OrganizationDirectory organization;
    private final EmployeeDirectory employees;
    private final StoredFiles files;
    private final AuditService auditService;

    public RecruitmentCatalogService(
        JobOpeningRepository openingRepository,
        CandidateRepository candidateRepository,
        JobApplicationRepository applicationRepository,
        OrganizationDirectory organization,
        EmployeeDirectory employees,
        StoredFiles files,
        AuditService auditService
    ) {
        this.openingRepository = openingRepository;
        this.candidateRepository = candidateRepository;
        this.applicationRepository = applicationRepository;
        this.organization = organization;
        this.employees = employees;
        this.files = files;
        this.auditService = auditService;
    }

    // ---- Openings ----------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<JobOpeningDto> getOpenings() {
        UUID tenantId = TenantContext.requireTenantId();
        return toOpeningDtos(tenantId, openingRepository.findAllByTenantIdOrderByCreatedAtUtcDesc(tenantId));
    }

    @Transactional
    public Result<JobOpeningDto> createOpening(SaveJobOpeningRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        JobOpening opening = new JobOpening();
        opening.setTenantId(tenantId);
        return saveOpening(tenantId, opening, req, null);
    }

    @Transactional
    public Result<JobOpeningDto> updateOpening(UUID id, SaveJobOpeningRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        return Result.of(openingRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("REC-001", "Job opening not found."))
            .flatMap(o -> saveOpening(tenantId, o, req, toOpeningDtos(tenantId, List.of(o)).getFirst()));
    }

    private Result<JobOpeningDto> saveOpening(UUID tenantId, JobOpening opening, SaveJobOpeningRequest req, JobOpeningDto before) {
        String code = req.code().trim().toUpperCase(Locale.ROOT);
        if (openingRepository.existsByTenantIdAndCodeIgnoreCaseAndIdNot(tenantId, code, opening.getId())) {
            return Result.failure(DomainError.conflict("REC-002", "A job opening with code " + code + " already exists."));
        }
        boolean orgValid = organization.departmentNames(tenantId).containsKey(req.departmentId())
            && organization.designationTitles(tenantId).containsKey(req.designationId())
            && organization.branchNames(tenantId).containsKey(req.branchId());
        if (!orgValid) {
            return Result.failure(DomainError.notFound("REC-003", "Department, designation or branch not found."));
        }
        if (req.hiringManagerEmployeeId() != null && !employees.employeeExists(tenantId, req.hiringManagerEmployeeId())) {
            return Result.failure(DomainError.notFound("REC-004", "Hiring manager not found."));
        }
        opening.setCode(code);
        opening.setTitle(req.title().trim());
        opening.setDepartmentId(req.departmentId());
        opening.setDesignationId(req.designationId());
        opening.setBranchId(req.branchId());
        opening.setEmploymentType(req.employmentType());
        opening.setPositions(req.positions());
        opening.setDescription(req.description() == null ? "" : req.description().trim());
        opening.setStatus(req.status());
        opening.setHiringManagerEmployeeId(req.hiringManagerEmployeeId());
        opening.setTargetDate(req.targetDate());
        openingRepository.save(opening);
        JobOpeningDto after = toOpeningDtos(tenantId, List.of(opening)).getFirst();
        auditService.record(tenantId, "JobOpening", opening.getId(), before == null ? "Create" : "Update", before, after);
        return Result.success(after);
    }

    List<JobOpeningDto> toOpeningDtos(UUID tenantId, List<JobOpening> openings) {
        Map<UUID, String> departments = organization.departmentNames(tenantId);
        Map<UUID, String> designations = organization.designationTitles(tenantId);
        Map<UUID, String> branches = organization.branchNames(tenantId);
        Map<UUID, Long> hired = IdCount.toMap(applicationRepository.countByOpeningInStage(tenantId, ApplicationStage.Hired));
        Map<UUID, String> managers = employees.names(tenantId,
            openings.stream().map(JobOpening::getHiringManagerEmployeeId).filter(Objects::nonNull).toList());
        return openings.stream().map(o -> new JobOpeningDto(o.getId(), o.getCode(), o.getTitle(), o.getDepartmentId(),
            departments.getOrDefault(o.getDepartmentId(), ""), o.getDesignationId(), designations.getOrDefault(o.getDesignationId(), ""),
            o.getBranchId(), branches.getOrDefault(o.getBranchId(), ""), o.getEmploymentType(), o.getPositions(),
            hired.getOrDefault(o.getId(), 0L),
            o.getDescription(), o.getStatus(), o.getHiringManagerEmployeeId(),
            o.getHiringManagerEmployeeId() == null ? null : managers.getOrDefault(o.getHiringManagerEmployeeId(), ""), o.getTargetDate())).toList();
    }

    // ---- Candidates --------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<CandidateDto> getCandidates() {
        UUID tenantId = TenantContext.requireTenantId();
        return candidateRepository.findAllByTenantIdOrderByFullNameAsc(tenantId).stream().map(RecruitmentCatalogService::toCandidateDto).toList();
    }

    @Transactional
    public Result<CandidateDto> createCandidate(SaveCandidateRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        Candidate candidate = new Candidate();
        candidate.setTenantId(tenantId);
        return saveCandidate(tenantId, candidate, req, null);
    }

    @Transactional
    public Result<CandidateDto> updateCandidate(UUID id, SaveCandidateRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        return findCandidate(tenantId, id).flatMap(c -> saveCandidate(tenantId, c, req, toCandidateDto(c)));
    }

    private Result<CandidateDto> saveCandidate(UUID tenantId, Candidate candidate, SaveCandidateRequest req, CandidateDto before) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (candidateRepository.existsByTenantIdAndEmailIgnoreCaseAndIdNot(tenantId, email, candidate.getId())) {
            return Result.failure(DomainError.conflict("REC-005", "A candidate with this email already exists."));
        }
        candidate.setFullName(req.fullName().trim());
        candidate.setEmail(email);
        candidate.setPhone(blankToNull(req.phone()));
        candidate.setSource(req.source());
        candidate.setCurrentCompany(blankToNull(req.currentCompany()));
        candidate.setExperienceYears(req.experienceYears());
        candidate.setNotes(req.notes() == null ? "" : req.notes().trim());
        candidateRepository.save(candidate);
        CandidateDto after = toCandidateDto(candidate);
        auditService.record(tenantId, "Candidate", candidate.getId(), before == null ? "Create" : "Update", before, after);
        return Result.success(after);
    }

    @Transactional
    public Result<CandidateDto> uploadResume(UUID id, MultipartFile file) {
        UUID tenantId = TenantContext.requireTenantId();
        return findCandidate(tenantId, id).flatMap(candidate -> {
            Result<StoredFile> stored = files.store(tenantId + "/recruitment/" + id, file,
                DomainError.external("REC-006", "Failed to store the resume."));
            return stored.map(s -> {
                candidate.setResumeStorageKey(s.storageKey());
                candidate.setResumeFileName(s.fileName());
                candidate.setResumeContentType(s.contentType());
                candidateRepository.save(candidate);
                auditService.record(tenantId, "Candidate", id, "UploadResume", null, s.fileName());
                return toCandidateDto(candidate);
            });
        });
    }

    @Transactional(readOnly = true)
    public Result<DownloadedFile> downloadResume(UUID id) {
        UUID tenantId = TenantContext.requireTenantId();
        return findCandidate(tenantId, id).flatMap(c -> files.open(c.getResumeFileName(), c.getResumeContentType(), c.getResumeStorageKey(),
            DomainError.notFound("REC-007", "Resume not found.")));
    }

    Result<Candidate> findCandidate(UUID tenantId, UUID id) {
        return Result.of(candidateRepository.findByIdAndTenantId(id, tenantId), DomainError.notFound("REC-008", "Candidate not found."));
    }

    private static CandidateDto toCandidateDto(Candidate c) {
        return new CandidateDto(c.getId(), c.getFullName(), c.getEmail(), c.getPhone(), c.getSource(), c.getCurrentCompany(),
            c.getExperienceYears(), c.getResumeFileName(), c.getNotes());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
