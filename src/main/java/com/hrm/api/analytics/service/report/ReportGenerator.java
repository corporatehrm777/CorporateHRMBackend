package com.hrm.api.analytics.service.report;

import com.hrm.api.analytics.dto.AnalyticsDtos.ReportType;
import java.util.Set;

/**
 * Strategy for one family of reports. New reports are added by registering a new generator,
 * without modifying the export service (Open/Closed).
 */
public interface ReportGenerator {

    /** Report family shown in the catalogue (SRS 21: Employee, Attendance, Leave). */
    String category();

    Set<ReportType> supports();

    ReportTable generate(ReportType type, ReportContext context);
}
