package com.hrm.api.recruitment.domain;

public final class RecruitmentEnums {

    private RecruitmentEnums() {}

    public enum OpeningStatus { Draft, Open, OnHold, Closed, Filled }

    /** Hiring pipeline; Hired, Rejected and Withdrawn are final. */
    public enum ApplicationStage { Applied, Screening, Interview, Offer, Hired, Rejected, Withdrawn }

    public enum OfferStatus { NotExtended, Extended, Accepted, Declined }

    public enum CandidateSource { Referral, JobPortal, CareersSite, Agency, Campus, Other }

    public enum InterviewMode { InPerson, Video, Phone }

    public enum InterviewResult { Pending, Passed, Failed, NoShow }
}
