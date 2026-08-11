package com.thdc.sems.application.controller;

import com.thdc.sems.application.dto.request.AttendanceCreateRequest;
import com.thdc.sems.application.dto.response.ApiResponse;
import com.thdc.sems.application.dto.response.AttendanceAnalyticsResponse;
import com.thdc.sems.application.dto.response.AttendanceResponse;
import com.thdc.sems.application.dto.response.AttendanceSummaryResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import com.thdc.sems.domain.attendance.service.AttendanceService;
import com.thdc.sems.infrastructure.security.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * REST Controller for attendance tracking and analytics.
 * All endpoints are role-aware via {@link com.thdc.sems.domain.common.security.AttendanceScopeResolver}.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Tag(name = "Attendance", description = "API endpoints for attendance tracking and analytics")
@RestController
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    // ------------------------------------------------------------------
    // Paginated list
    // ------------------------------------------------------------------

    @Operation(summary = "List attendance records",
        description = "Paginated attendance records scoped to the caller's role")
    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<AttendanceResponse>>> getAttendances(
            @Parameter(description = "Page number (0-based)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size")            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Filter by date")       @RequestParam(required = false) LocalDate date,
            @Parameter(description = "Filter by status")     @RequestParam(required = false) String status,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
            attendanceService.getAttendances(page, size, date, status, principal(authentication))));
    }

    // ------------------------------------------------------------------
    // Check-in / check-out
    // ------------------------------------------------------------------

    @Operation(summary = "Create attendance record",
        description = "Check-in / check-out for the current employee (or a specified employee if authorized)")
    @PreAuthorize("isAuthenticated()")
    @PostMapping
    public ResponseEntity<ApiResponse<AttendanceResponse>> createAttendance(
            @RequestBody AttendanceCreateRequest request,
            Authentication authentication) {
        AttendanceResponse response = attendanceService.createAttendance(request, principal(authentication));
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Attendance recorded successfully", response));
    }

    // ------------------------------------------------------------------
    // Personal summary
    // ------------------------------------------------------------------

    @Operation(summary = "Personal attendance summary",
        description = "Attendance summary for the current user over a date range")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/my-summary")
    public ResponseEntity<ApiResponse<AttendanceSummaryResponse>> getMySummary(
            @Parameter(description = "Start date") @RequestParam(required = false) LocalDate from,
            @Parameter(description = "End date")   @RequestParam(required = false) LocalDate to,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
            attendanceService.getMySummary(from, to, principal(authentication))));
    }

    // ------------------------------------------------------------------
    // Analytics
    // ------------------------------------------------------------------

    @Operation(summary = "Attendance analytics",
        description = "Role-aware daily series and status breakdown over a date range")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/analytics")
    public ResponseEntity<ApiResponse<AttendanceAnalyticsResponse>> getAnalytics(
            @Parameter(description = "Start date") @RequestParam(required = false) LocalDate from,
            @Parameter(description = "End date")   @RequestParam(required = false) LocalDate to,
            Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.success(
            attendanceService.getAnalytics(from, to, principal(authentication))));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private CustomUserDetails principal(Authentication authentication) {
        if (authentication == null
                || !(authentication.getPrincipal() instanceof CustomUserDetails details)) {
            throw new AccessDeniedException("Invalid authentication principal");
        }
        return details;
    }
}
