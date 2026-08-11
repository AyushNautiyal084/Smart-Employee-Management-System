package com.thdc.sems.application.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceAnalyticsResponse {

    private LocalDate from;
    private LocalDate to;
    private List<DailyDatum> daily;
    private StatusSummary summary;
    private List<StatusCount> byStatus;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DailyDatum {
        private LocalDate date;
        private long present;
        private long absent;
        private long late;
        private long halfDay;
        private long onLeave;
        private long workFromHome;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StatusSummary {
        private long totalRecords;
        private long present;
        private long absent;
        private long late;
        private long halfDay;
        private long onLeave;
        private long workFromHome;
        private double attendanceRate;
        private BigDecimal totalWorkingHours;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StatusCount {
        private String status;
        private long count;
    }
}
