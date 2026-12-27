package com.hrm.api.communications.domain;

public final class CommunicationEnums {

    private CommunicationEnums() {}

    public enum AnnouncementPriority { Normal, Important, Urgent }

    /** Audience of an announcement (SRS 13): whole company, branches, departments, designations or selected employees. */
    public enum AnnouncementTargetType { Company, Branch, Department, Designation, Employee }

    /** Notification events (SRS 13, 20.2); each can be switched on or off per channel by the company (PND-012). */
    public enum NotificationEventType {
        LeaveSubmitted,
        LeaveApproved,
        LeaveRejected,
        LeaveCancelled,
        RegularizationSubmitted,
        RegularizationReviewed,
        MissingPunch,
        LateArrivalLimitExceeded,
        Announcement,
        HrUpdate,
        BiometricSyncFailed,
        PayslipPublished,
        ExpenseSubmitted,
        ExpenseDecided,
        InterviewScheduled,
        ApplicationStageChanged,
        ReviewCycleLaunched,
        ReviewSubmitted,
        GoalAssigned,
        TrainingEnrollmentChanged,
        AssetAssigned,
        HelpdeskTicketUpdated
    }

    public enum EmailDeliveryStatus { NotRequested, Pending, Sent, Failed }
}
