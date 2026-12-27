package com.hrm.api.attendance.service;

import com.hrm.api.attendance.event.PunchesIngestedEvent;
import com.hrm.api.leave.event.LeaveApprovedEvent;
import com.hrm.api.leave.event.LeaveCancelledEvent;
import com.hrm.api.shared.persistence.ConcurrencyRetry;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.holidays.event.HolidaysChangedEvent;
import com.hrm.api.shifts.domain.ShiftEnums;
import com.hrm.api.shifts.event.ShiftScheduleChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Keeps attendance consistent with leave decisions and newly ingested punches. */
@Component
public class AttendanceEventListener {

    private static final Logger log = LoggerFactory.getLogger(AttendanceEventListener.class);

    private final AttendanceProcessingService processing;

    private final ConcurrencyRetry retry;

    public AttendanceEventListener(AttendanceProcessingService processing, ConcurrencyRetry retry) {
        this.processing = processing;
        this.retry = retry;
    }

    /**
     * Same transaction as the approval, so the leave and its attendance effect commit together. The
     * days are recalculated, which applies leave precedence and the sandwich rule in one place.
     */
    @EventListener
    public void onLeaveApproved(LeaveApprovedEvent e) {
        processing.process(e.tenantId(), e.fromDate(), e.toDate(), e.employeeId(), false);
    }

    /** Recalculate from punches now that the leave no longer applies. */
    @EventListener
    public void onLeaveCancelled(LeaveCancelledEvent e) {
        processing.process(e.tenantId(), e.fromDate(), e.toDate(), e.employeeId(), false);
    }

    /** SHF-018: open attendance follows schedule changes; runs after commit, off the request thread. */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onScheduleChanged(ShiftScheduleChangedEvent e) {
        TenantContext.setTenant(e.tenantId(), false);
        try {
            retry.run("Schedule-change recalculation", () -> processing.recalculateAfterScheduleChange(e.tenantId(), e.level(), e.targetId(), e.from(), e.to()));
        } catch (RuntimeException ex) {
            log.error("Attendance recalculation after schedule change failed for tenant {}", e.tenantId(), ex);
        } finally {
            TenantContext.clear();
        }
    }

    /** Holiday changes re-evaluate open attendance on the affected dates for the whole company. */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onHolidaysChanged(HolidaysChangedEvent e) {
        TenantContext.setTenant(e.tenantId(), false);
        try {
            retry.run("Holiday-change recalculation", () -> processing.recalculateAfterScheduleChange(e.tenantId(), ShiftEnums.ShiftAssignmentLevel.Company, null, e.from(), e.to()));
        } catch (RuntimeException ex) {
            log.error("Attendance recalculation after holiday change failed for tenant {}", e.tenantId(), ex);
        } finally {
            TenantContext.clear();
        }
    }

    /** Runs after the ingestion commits, off the request thread, in the tenant's scope. */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPunchesIngested(PunchesIngestedEvent e) {
        TenantContext.setTenant(e.tenantId(), false);
        try {
            retry.run("Punch ingestion recalculation", () -> processing.process(e.tenantId(), e.fromDate(), e.toDate(), e.employeeId(), false));
        } catch (RuntimeException ex) {
            log.error("Attendance recalculation failed for tenant {} ({} to {})", e.tenantId(), e.fromDate(), e.toDate(), ex);
        } finally {
            TenantContext.clear();
        }
    }
}
