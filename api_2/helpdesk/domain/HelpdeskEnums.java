package com.hrm.api.helpdesk.domain;

public final class HelpdeskEnums {

    private HelpdeskEnums() {}

    public enum TicketStatus { Open, InProgress, WaitingOnEmployee, Resolved, Closed }

    public enum TicketPriority { Low, Medium, High, Urgent }
}
