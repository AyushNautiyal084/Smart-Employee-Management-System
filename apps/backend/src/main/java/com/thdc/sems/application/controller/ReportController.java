package com.thdc.sems.application.controller;

import com.thdc.sems.application.dto.response.ApiResponse;
import com.thdc.sems.application.dto.response.LeaveSummaryReport;
import com.thdc.sems.domain.leave.service.LeaveReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for report endpoints.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Tag(name = "Reports", description = "API endpoints for leave reports")
@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    private final LeaveReportService leaveReportService;

    @Operation(summary = "Leave summary report", description = "Generates a leave summary report per employee for the year")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER')")
    @GetMapping("/leave/summary")
    public ResponseEntity<ApiResponse<List<LeaveSummaryReport>>> getLeaveSummaryReport(
        @Parameter(description = "Report year") @RequestParam(required = false) Integer year) {
        List<LeaveSummaryReport> response = leaveReportService.getLeaveSummaryReport(year);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Leave summary by department", description = "Generates a leave summary report for a department")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER')")
    @GetMapping("/leave/by-department")
    public ResponseEntity<ApiResponse<List<LeaveSummaryReport>>> getLeaveSummaryByDepartment(
        @Parameter(description = "Department ID") @RequestParam Long departmentId,
        @Parameter(description = "Report year") @RequestParam(required = false) Integer year) {
        List<LeaveSummaryReport> response = leaveReportService.getLeaveSummaryByDepartment(departmentId, year);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Leave summary by employee", description = "Generates a leave summary report for a specific employee")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER')")
    @GetMapping("/leave/by-employee")
    public ResponseEntity<ApiResponse<LeaveSummaryReport>> getLeaveSummaryByEmployee(
        @Parameter(description = "Employee ID") @RequestParam Long employeeId,
        @Parameter(description = "Report year") @RequestParam(required = false) Integer year) {
        LeaveSummaryReport response = leaveReportService.getLeaveSummaryByEmployee(employeeId, year);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
