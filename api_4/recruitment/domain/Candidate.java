package com.hrm.api.recruitment.domain;

import com.hrm.api.shared.domain.TenantScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;

@Entity
@Table(name = "candidates",
    uniqueConstraints = @UniqueConstraint(name = "ux_candidates_email", columnNames = {"tenant_id", "email"}),
    indexes = @Index(name = "ix_candidates_name", columnList = "tenant_id, full_name"))
public class Candidate extends TenantScopedEntity {

    @Column(name = "full_name", nullable = false, length = 200)
    private String fullName = "";

    @Column(name = "email", nullable = false, length = 200)
    private String email = "";

    @Column(name = "phone", length = 32)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 24)
    private RecruitmentEnums.CandidateSource source = RecruitmentEnums.CandidateSource.Other;

    @Column(name = "current_company", length = 150)
    private String currentCompany;

    @Column(name = "experience_years", precision = 4, scale = 1)
    private BigDecimal experienceYears;

    @Column(name = "resume_storage_key", length = 500)
    private String resumeStorageKey;

    @Column(name = "resume_file_name", length = 255)
    private String resumeFileName;

    @Column(name = "resume_content_type", length = 120)
    private String resumeContentType;

    @Column(name = "notes", length = 2000)
    private String notes = "";

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public RecruitmentEnums.CandidateSource getSource() { return source; }
    public void setSource(RecruitmentEnums.CandidateSource source) { this.source = source; }
    public String getCurrentCompany() { return currentCompany; }
    public void setCurrentCompany(String currentCompany) { this.currentCompany = currentCompany; }
    public BigDecimal getExperienceYears() { return experienceYears; }
    public void setExperienceYears(BigDecimal experienceYears) { this.experienceYears = experienceYears; }
    public String getResumeStorageKey() { return resumeStorageKey; }
    public void setResumeStorageKey(String resumeStorageKey) { this.resumeStorageKey = resumeStorageKey; }
    public String getResumeFileName() { return resumeFileName; }
    public void setResumeFileName(String resumeFileName) { this.resumeFileName = resumeFileName; }
    public String getResumeContentType() { return resumeContentType; }
    public void setResumeContentType(String resumeContentType) { this.resumeContentType = resumeContentType; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
