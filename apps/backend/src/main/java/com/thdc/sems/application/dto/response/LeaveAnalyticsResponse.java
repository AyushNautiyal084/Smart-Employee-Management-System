package com.thdc.sems.application.dto.response;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaveAnalyticsResponse {

    private List<LeaveTypeDatum> byType;
    private List<LeaveMonthDatum> byMonth;
    private List<DepartmentLeaveDatum> byDepartment;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LeaveTypeDatum {
        private String type;
        private String label;
        private int days;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LeaveMonthDatum {
        private int month;
        private String monthLabel;
        private int days;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DepartmentLeaveDatum {
        private String name;
        private int approvedDays;
        private int pendingDays;
    }
}
