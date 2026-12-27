package com.hrm.api.metadata.service;

import com.hrm.api.analytics.dto.AnalyticsDtos.ReportType;
import com.hrm.api.assets.domain.AssetEnums;
import com.hrm.api.assistant.domain.AssistantEnums;
import com.hrm.api.attendance.domain.AttendanceEnums;
import com.hrm.api.biometrics.domain.BiometricEnums;
import com.hrm.api.communications.domain.CommunicationEnums;
import com.hrm.api.employees.domain.EmployeeEnums;
import com.hrm.api.expenses.domain.ExpenseEnums;
import com.hrm.api.helpdesk.domain.HelpdeskEnums;
import com.hrm.api.holidays.domain.HolidayEnums;
import com.hrm.api.leave.domain.LeaveEnums;
import com.hrm.api.metadata.dto.MetadataDtos.EnumCatalogDto;
import com.hrm.api.payroll.domain.PayrollEnums;
import com.hrm.api.performance.domain.PerformanceEnums;
import com.hrm.api.recruitment.domain.RecruitmentEnums;
import com.hrm.api.shared.web.EnumLabels;
import com.hrm.api.shifts.domain.ShiftEnums;
import com.hrm.api.tenants.domain.TenantEnums;
import com.hrm.api.training.domain.TrainingEnums;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/** Builds the enum catalogue once; enum values are part of the API contract (also in OpenAPI). */
@Service
public class MetadataService {

    private final EnumCatalogDto catalog;

    public MetadataService() {
        Map<String, List<EnumLabels.Option>> enums = new LinkedHashMap<>();
        add(enums, AttendanceEnums.AttendanceStatus.class);
        add(enums, AttendanceEnums.PunchEventType.class);
        add(enums, AttendanceEnums.RegularizationStatus.class);
        add(enums, AttendanceEnums.AttendanceIntervalType.class);
        add(enums, BiometricEnums.BiometricProviderType.class);
        add(enums, BiometricEnums.BiometricAuthType.class);
        add(enums, BiometricEnums.TimestampFormat.class);
        add(enums, BiometricEnums.SyncTriggerMode.class);
        add(enums, BiometricEnums.SyncLogStatus.class);
        add(enums, CommunicationEnums.AnnouncementPriority.class);
        add(enums, CommunicationEnums.AnnouncementTargetType.class);
        add(enums, CommunicationEnums.NotificationEventType.class);
        add(enums, CommunicationEnums.EmailDeliveryStatus.class);
        add(enums, EmployeeEnums.EmploymentType.class);
        add(enums, EmployeeEnums.EmploymentStatus.class);
        add(enums, EmployeeEnums.ProbationStatus.class);
        add(enums, EmployeeEnums.DocumentCategory.class);
        add(enums, HolidayEnums.HolidayScopeType.class);
        add(enums, LeaveEnums.LeaveAccrualFrequency.class);
        add(enums, LeaveEnums.LeaveApprovalLevels.class);
        add(enums, LeaveEnums.LeaveApplicationStatus.class);
        add(enums, LeaveEnums.LeaveTransactionType.class);
        add(enums, LeaveEnums.LeaveApprovalDecision.class);
        add(enums, ShiftEnums.ShiftAssignmentLevel.class);
        add(enums, ShiftEnums.AssignmentScheduleType.class);
        add(enums, ShiftEnums.AlternateSaturdayPattern.class);
        add(enums, ShiftEnums.ShortDayStatus.class);
        add(enums, TenantEnums.LateEscalation.class);
        add(enums, PayrollEnums.SalaryComponentType.class);
        add(enums, PayrollEnums.ComponentCalculation.class);
        add(enums, PayrollEnums.PayrollRunStatus.class);
        add(enums, PayrollEnums.PayDayBasis.class);
        add(enums, RecruitmentEnums.OpeningStatus.class);
        add(enums, RecruitmentEnums.ApplicationStage.class);
        add(enums, RecruitmentEnums.OfferStatus.class);
        add(enums, RecruitmentEnums.CandidateSource.class);
        add(enums, RecruitmentEnums.InterviewMode.class);
        add(enums, RecruitmentEnums.InterviewResult.class);
        add(enums, PerformanceEnums.CycleStatus.class);
        add(enums, PerformanceEnums.GoalStatus.class);
        add(enums, PerformanceEnums.ReviewStatus.class);
        add(enums, ExpenseEnums.ClaimStatus.class);
        add(enums, AssetEnums.AssetStatus.class);
        add(enums, AssetEnums.AssetCondition.class);
        add(enums, TrainingEnums.DeliveryMode.class);
        add(enums, TrainingEnums.SessionStatus.class);
        add(enums, TrainingEnums.EnrollmentStatus.class);
        add(enums, HelpdeskEnums.TicketStatus.class);
        add(enums, HelpdeskEnums.TicketPriority.class);
        add(enums, AssistantEnums.AnswerMode.class);
        add(enums, ReportType.class);
        this.catalog = new EnumCatalogDto(Map.copyOf(enums));
    }

    public EnumCatalogDto enums() {
        return catalog;
    }

    private static <E extends Enum<E>> void add(Map<String, List<EnumLabels.Option>> target, Class<E> type) {
        target.put(type.getSimpleName(), EnumLabels.options(type));
    }
}
