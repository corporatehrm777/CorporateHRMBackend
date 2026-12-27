package com.hrm.api.training.domain;

public final class TrainingEnums {

    private TrainingEnums() {}

    public enum DeliveryMode { Classroom, Virtual, SelfPaced }

    public enum SessionStatus { Scheduled, Completed, Cancelled }

    /** Enrolled, Attended and Completed hold a seat; NoShow and Cancelled do not. */
    public enum EnrollmentStatus { Enrolled, Attended, Completed, NoShow, Cancelled }
}
