package com.medical.health.controller;

import com.medical.health.common.ApiResponse;
import com.medical.health.report.ReportFormat;
import com.medical.health.report.ReportTable;
import com.medical.health.report.ReportType;
import com.medical.health.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Reports", description = "Operational and financial reporting with PDF and Excel export")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/{type}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','ACCOUNTANT')")
    @Operation(summary = "Generate a report as data",
            description = "Period defaults to the current month to date. Snapshot reports (PHARMACY, INVENTORY) ignore the dates.")
    public ResponseEntity<ApiResponse<ReportTable>> generate(
            @PathVariable ReportType type,
            @RequestParam(required = false) UUID hospitalId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(
                reportService.generate(type, hospitalId, from, to), "Report generated"));
    }

    @GetMapping("/{type}/export")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','HOSPITAL_ADMIN','ACCOUNTANT')")
    @Operation(summary = "Download a report as PDF or Excel")
    public ResponseEntity<byte[]> export(
            @PathVariable ReportType type,
            @RequestParam ReportFormat format,
            @RequestParam(required = false) UUID hospitalId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        ReportService.ExportedReport report = reportService.export(type, format, hospitalId, from, to);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"%s\"".formatted(report.filename()))
                .contentType(MediaType.parseMediaType(report.contentType()))
                .body(report.content());
    }
}
