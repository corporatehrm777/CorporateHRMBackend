package com.hrm.api.employees.domain;

public final class EmployeeEnums {
    private EmployeeEnums() {}

    public enum EmploymentType { FullTime, PartTime, Contract, Intern }
    public enum EmploymentStatus { Active, OnNotice, Resigned, Terminated, Inactive }
    public enum ProbationStatus { OnProbation, Confirmed, Extended }
    public enum DocumentCategory { Identity, Contract, OfferLetter, Tax, Certification, ExitClearance, Other }
}
