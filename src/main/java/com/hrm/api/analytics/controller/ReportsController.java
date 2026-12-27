package com.hrm.api.analytics.controller;

import com.hrm.api.analytics.dto.AnalyticsDtos.ReportCatalogItemDto;
import com.hrm.api.analytics.dto.AnalyticsDtos.ReportPreviewDto;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import java.util.List;
import com.hrm.api.analytics.dto.AnalyticsDtos.ReportType;
import com.hrm.api.analytics.service.ReportExportService;
import com.hrm.api.shared.security.PermissionsCatalog;
import com.hrm.api.shared.security.RequiresPermission;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import com.hrm.api.shared.web.FileResponses;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportsController {

    private final ReportExportService reportService;
    private final ObjectMapper objectMapper;

    public ReportsController(ReportExportService reportService, ObjectMapper objectMapper) {
        this.reportService = reportService;
        this.objectMapper = objectMapper;
    }

    private byte[] toJson(ReportPreviewDto report) {
        try {
            return objectMapper.writeValueAsBytes(report);
        } catch (JacksonException ex) {
            throw new IllegalStateException("Could not serialize the report export.", ex);
        }
    }

    @GetMapping("/catalog")
    @RequiresPermission({PermissionsCatalog.Reports.VIEW_ALL, PermissionsCatalog.Reports.VIEW_TEAM})
    public List<ReportCatalogItemDto> catalog() {
        return reportService.catalog();
    }

    @GetMapping("/preview")
    @RequiresPermission({PermissionsCatalog.Reports.VIEW_ALL, PermissionsCatalog.Reports.VIEW_TEAM})
    public ReportPreviewDto preview(
        @RequestParam ReportType reportType,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) UUID branchId,
        @RequestParam(required = false) UUID departmentId
    ) {
        return reportService.generate(reportType, fromDate, toDate, branchId, departmentId);
    }

    @GetMapping("/export")
    @RequiresPermission(PermissionsCatalog.Reports.EXPORT)
    public ResponseEntity<Resource> export(
        @RequestParam ReportType reportType,
        @RequestParam(defaultValue = "csv") String format,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
        @RequestParam(required = false) UUID branchId,
        @RequestParam(required = false) UUID departmentId
    ) {
        if (!"csv".equalsIgnoreCase(format) && !"json".equalsIgnoreCase(format)) {
            throw new IllegalArgumentException("format must be 'csv' or 'json'.");
        }
        ReportPreviewDto report = reportService.generate(reportType, fromDate, toDate, branchId, departmentId);
        if ("json".equalsIgnoreCase(format)) {
            return FileResponses.attachment(reportType.name() + ".json", MediaType.APPLICATION_JSON_VALUE, new ByteArrayResource(toJson(report)));
        }
        byte[] csv = reportService.toCsv(report).getBytes(StandardCharsets.UTF_8);
        return FileResponses.attachment(reportType.name() + ".csv", "text/csv; charset=utf-8", new ByteArrayResource(csv));
    }
}
