package com.thdc.sems.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStatsResponse {

    private long totalEmployees;
    private long activeEmployees;
    private long presentToday;
    private long absentToday;
    private long onLeaveToday;
    private double attendanceRate;
    private long pendingApprovals;
    private long newHiresThisMonth;
    private long departmentsCount;
    private double averageWorkingHours;
}
