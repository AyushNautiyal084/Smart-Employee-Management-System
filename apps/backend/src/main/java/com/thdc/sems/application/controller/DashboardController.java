package com.thdc.sems.application.controller;

import com.thdc.sems.application.dto.response.ApiResponse;
import com.thdc.sems.application.dto.response.DashboardActivityItem;
import com.thdc.sems.application.dto.response.DashboardStatsResponse;
import com.thdc.sems.application.dto.response.LeaveAnalyticsResponse;
import com.thdc.sems.application.dto.response.ManagerDashboardStatsResponse;
import com.thdc.sems.application.dto.response.MyDashboardStatsResponse;
import com.thdc.sems.domain.dashboard.service.DashboardService;
import com.thdc.sems.infrastructure.security.CustomUserDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST Controller for role-scoped dashboard endpoints.
 * All KPI, analytics, and recent-activity endpoints are served here.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Tag(name = "Dashboard", description = "API endpoints for role-scoped dashboards")
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    // ------------------------------------------------------------------
    // Org-wide stats
    // ------------------------------------------------------------------

    @Operation(summary = "Org-wide dashboard stats",
        description = "KPIs for the whole organization (total employees, present today, leave, pending approvals, etc.)")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'SUPER_ADMIN')")
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<DashboardStatsResponse>> getOrgStats() {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getOrgStats()));
    }

    // ------------------------------------------------------------------
    // Manager stats
    // ------------------------------------------------------------------

    @Operation(summary = "Manager dashboard stats",
        description = "Team-scoped KPIs for the authenticated manager")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'SUPER_ADMIN')")
    @GetMapping("/manager/stats")
    public ResponseEntity<ApiResponse<ManagerDashboardStatsResponse>> getManagerStats(
            Authentication authentication) {
        return ResponseEntity.ok(
            ApiResponse.success(dashboardService.getManagerStats(principal(authentication))));
    }

    // ------------------------------------------------------------------
    // Personal stats
    // ------------------------------------------------------------------

    @Operation(summary = "Personal dashboard stats",
        description = "KPIs for the authenticated user's own data")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/my-stats")
    public ResponseEntity<ApiResponse<MyDashboardStatsResponse>> getMyStats(
            Authentication authentication) {
        return ResponseEntity.ok(
            ApiResponse.success(dashboardService.getMyStats(principal(authentication))));
    }

    // ------------------------------------------------------------------
    // Recent activity
    // ------------------------------------------------------------------

    @Operation(summary = "Recent activity feed",
        description = "Role-scoped recent activity (audit logs for admin/hr/manager, notifications for employee)")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/recent-activity")
    public ResponseEntity<ApiResponse<List<DashboardActivityItem>>> getRecentActivity(
            Authentication authentication) {
        return ResponseEntity.ok(
            ApiResponse.success(dashboardService.getRecentActivity(principal(authentication))));
    }

    // ------------------------------------------------------------------
    // Leave analytics
    // ------------------------------------------------------------------

    @Operation(summary = "Leave analytics",
        description = "Org-wide leave analytics by type, month, and department")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'SUPER_ADMIN')")
    @GetMapping("/leave-analytics")
    public ResponseEntity<ApiResponse<LeaveAnalyticsResponse>> getLeaveAnalytics(
            @Parameter(description = "Report year") @RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(ApiResponse.success(dashboardService.getLeaveAnalytics(year)));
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
