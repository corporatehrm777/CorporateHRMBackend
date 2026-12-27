package com.hrm.api.employees.service;

import com.hrm.api.employees.domain.Employee;
import com.hrm.api.employees.domain.EmployeeDocument;
import com.hrm.api.employees.domain.EmployeeEmploymentDetail;
import com.hrm.api.employees.domain.EmployeeEnums;
import com.hrm.api.employees.domain.EmployeePersonalDetail;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeDetailDto;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeDocumentDto;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeReportingHistoryDto;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeStatusHistoryDto;
import com.hrm.api.employees.repository.EmployeeDocumentRepository;
import com.hrm.api.employees.repository.EmployeeEmploymentDetailRepository;
import com.hrm.api.employees.repository.EmployeePersonalDetailRepository;
import com.hrm.api.employees.repository.EmployeeReportingHistoryRepository;
import com.hrm.api.employees.repository.EmployeeRepository;
import com.hrm.api.employees.repository.EmployeeStatusHistoryRepository;
import com.hrm.api.organization.service.OrganizationDirectory;
import com.hrm.api.shared.security.CurrentUser;
import com.hrm.api.shared.security.PermissionsCatalog;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Builds the employee profile view; shared by the query and command services (DRY). */
@Component
public class EmployeeDetailAssembler {

    private final EmployeeRepository employeeRepository;
    private final EmployeePersonalDetailRepository personalRepository;
    private final EmployeeEmploymentDetailRepository employmentRepository;
    private final EmployeeDocumentRepository documentRepository;
    private final EmployeeStatusHistoryRepository statusHistoryRepository;
    private final EmployeeReportingHistoryRepository reportingHistoryRepository;
    private final OrganizationDirectory organization;

    public EmployeeDetailAssembler(
        EmployeeRepository employeeRepository,
        EmployeePersonalDetailRepository personalRepository,
        EmployeeEmploymentDetailRepository employmentRepository,
        EmployeeDocumentRepository documentRepository,
        EmployeeStatusHistoryRepository statusHistoryRepository,
        EmployeeReportingHistoryRepository reportingHistoryRepository,
        OrganizationDirectory organization
    ) {
        this.employeeRepository = employeeRepository;
        this.personalRepository = personalRepository;
        this.employmentRepository = employmentRepository;
        this.documentRepository = documentRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.reportingHistoryRepository = reportingHistoryRepository;
        this.organization = organization;
    }

    public EmployeeDetailDto toDetail(UUID tenantId, Employee e) {
        EmployeePersonalDetail p = personalRepository.findByEmployeeId(e.getId()).orElse(null);
        EmployeeEmploymentDetail d = employmentRepository.findByEmployeeId(e.getId()).orElse(null);
        String managerName = e.getReportingManagerId() == null ? ""
            : employeeRepository.findByIdAndTenantId(e.getReportingManagerId(), tenantId).map(Employee::getFullName).orElse("");
        boolean canSeeConfidential = CurrentUser.hasPermission(PermissionsCatalog.Employees.MANAGE_CONFIDENTIAL_DOCS);

        List<EmployeeDocumentDto> documents = documentRepository.findAllByTenantIdAndEmployeeIdAndIsCurrentTrueAndArchivedAtUtcIsNullOrderByUploadedAtUtcDesc(tenantId, e.getId())
            .stream().filter(doc -> !doc.isConfidential() || canSeeConfidential).map(EmployeeDetailAssembler::toDocumentDto).toList();
        List<EmployeeStatusHistoryDto> statusHistory = statusHistoryRepository
            .findAllByTenantIdAndEmployeeIdOrderByEffectiveFromDesc(tenantId, e.getId()).stream()
            .map(h -> new EmployeeStatusHistoryDto(h.getId(), h.getPreviousStatus(), h.getNewStatus(), h.getPreviousBranchId(),
                h.getNewBranchId(), h.getPreviousDepartmentId(), h.getNewDepartmentId(), h.getEffectiveFrom(), h.getReason(),
                h.getCreatedAtUtc()))
            .toList();
        List<EmployeeReportingHistoryDto> reportingHistory = reportingHistoryRepository
            .findAllByTenantIdAndEmployeeIdOrderByEffectiveFromDesc(tenantId, e.getId()).stream()
            .map(h -> new EmployeeReportingHistoryDto(h.getId(), h.getPreviousManagerId(), h.getNewManagerId(), h.getEffectiveFrom(),
                h.getReason(), h.getCreatedAtUtc()))
            .toList();

        return new EmployeeDetailDto(
            e.getId(), e.getEmployeeCode(), e.getFullName(), e.getWorkEmail(), e.getBiometricEmployeeCode(),
            e.getBranchId(), organization.branchNames(tenantId).getOrDefault(e.getBranchId(), ""),
            e.getDepartmentId(), organization.departmentNames(tenantId).getOrDefault(e.getDepartmentId(), ""),
            e.getDesignationId(), organization.designationTitles(tenantId).getOrDefault(e.getDesignationId(), ""),
            e.getReportingManagerId(), managerName, e.isAttendanceProcessingEnabled(),
            p != null ? p.getDateOfBirth() : null, p != null ? p.getPersonalEmail() : "",
            p != null ? p.getContactNumber() : "", p != null ? p.getAddress() : "",
            p != null ? p.getEmergencyContactName() : "", p != null ? p.getEmergencyContactPhone() : "",
            p != null ? p.getEmergencyContactRelation() : "",
            p == null || p.isShowBirthdayToPeers(), p == null || p.isShowAnniversaryToPeers(),
            d != null ? d.getJoiningDate() : null, d != null ? d.getExitDate() : null, d != null ? d.getLastWorkingDay() : null,
            d != null ? d.getEmploymentType() : EmployeeEnums.EmploymentType.FullTime,
            d != null ? d.getEmploymentStatus() : EmployeeEnums.EmploymentStatus.Active,
            d != null ? d.getProbationStatus() : EmployeeEnums.ProbationStatus.Confirmed,
            d != null ? d.getProbationEndDate() : null, d != null ? d.getResignationReason() : null,
            d != null ? d.getExitClearanceNotes() : null, d != null && d.isExitCleared(),
            documents, statusHistory, reportingHistory);
    }

    static EmployeeDocumentDto toDocumentDto(EmployeeDocument doc) {
        return new EmployeeDocumentDto(doc.getId(), doc.getEmployeeId(), doc.getDocumentGroupId(), doc.getTitle(), doc.getCategory(),
            doc.getFileName(), doc.getContentType(), doc.getSizeBytes(), doc.getVersion(), doc.isCurrent(), doc.isConfidential(),
            doc.getVersionNotes(), doc.getUploadedByUserId(), doc.getUploadedAtUtc(), doc.getArchivedAtUtc());
    }
}
