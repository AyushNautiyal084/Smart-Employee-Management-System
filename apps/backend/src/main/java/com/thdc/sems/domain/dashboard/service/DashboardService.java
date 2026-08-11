package com.thdc.sems.domain.dashboard.service;

import com.thdc.sems.application.dto.response.DashboardActivityItem;
import com.thdc.sems.application.dto.response.DashboardStatsResponse;
import com.thdc.sems.application.dto.response.LeaveAnalyticsResponse;
import com.thdc.sems.application.dto.response.ManagerDashboardStatsResponse;
import com.thdc.sems.application.dto.response.MyDashboardStatsResponse;
import com.thdc.sems.infrastructure.security.CustomUserDetails;

import java.util.List;

/**
 * Service interface for role-scoped dashboard operations.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public interface DashboardService {

    /** Org-wide KPIs (ADMIN, HR). */
    DashboardStatsResponse getOrgStats();

    /** Team-scoped KPIs (manager + admin/HR fallback). */
    ManagerDashboardStatsResponse getManagerStats(CustomUserDetails principal);

    /** Personal KPIs for the authenticated user. */
    MyDashboardStatsResponse getMyStats(CustomUserDetails principal);

    /** Role-scoped recent activity feed. */
    List<DashboardActivityItem> getRecentActivity(CustomUserDetails principal);

    /** Org-wide leave analytics for the given year. */
    LeaveAnalyticsResponse getLeaveAnalytics(Integer year);
}
