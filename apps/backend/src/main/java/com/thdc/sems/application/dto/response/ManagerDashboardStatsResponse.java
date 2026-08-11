package com.thdc.sems.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ManagerDashboardStatsResponse {

    private long teamSize;
    private long presentToday;
    private long onLeaveToday;
    private long pendingApprovals;
    private double teamAttendanceRate;
    private long lateToday;
    private long leaveDaysThisMonth;
}
