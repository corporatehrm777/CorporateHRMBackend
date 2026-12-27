package com.hrm.api.analytics.service.report;

import com.hrm.api.analytics.dto.AnalyticsDtos.ReportType;
import com.hrm.api.biometrics.dto.BiometricDtos.BiometricSyncLogDto;
import com.hrm.api.biometrics.service.BiometricSyncService;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/** Integration health report; company-wide scope only (operational data, not per-employee). */
@Component
public class BiometricReports implements ReportGenerator {

    private final BiometricSyncService biometrics;

    public BiometricReports(BiometricSyncService biometrics) {
        this.biometrics = biometrics;
    }

    @Override
    public String category() {
        return "Attendance";
    }

    @Override
    public Set<ReportType> supports() {
        return Set.of(ReportType.BiometricSynchronization);
    }

    @Override
    public ReportTable generate(ReportType type, ReportContext ctx) {
        ReportTable table = ReportTable.of(List.of("StartedAtUtc", "TriggerMode", "Status", "Retrieved", "Inserted", "Duplicates", "Unmapped", "Error"));
        if (!ctx.companyWide()) {
            return table;
        }
        for (BiometricSyncLogDto l : biometrics.syncLogsBetween(ctx.tenantId(), ctx.from().atStartOfDay().toInstant(ZoneOffset.UTC),
            ctx.to().plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC))) {
            table.add(l.startedAtUtc(), l.triggerMode(), l.status(), l.recordsRetrieved(), l.recordsInserted(), l.duplicatesSkipped(),
                l.unmappedCount(), l.errorMessage());
        }
        return table;
    }
}
