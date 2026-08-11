package com.thdc.sems.application.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MyDashboardStatsResponse {

    private int totalLeaveBalance;
    private long presentDays;
    private long leaveDays;
    private long lateDays;
    private long pendingMyLeaves;
    private double workingHoursThisMonth;
    private double attendanceRate;
}
