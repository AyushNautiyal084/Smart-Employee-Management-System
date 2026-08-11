package com.thdc.sems.application.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * Response DTO representing a single day in the leave calendar.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "A calendar day with leave entries and holidays")
public class LeaveCalendarDay {

    @Schema(description = "The calendar date", example = "2026-08-15")
    private LocalDate date;

    @Schema(description = "Whether this day is a holiday")
    private Boolean isHoliday;

    @Schema(description = "Holiday name if applicable")
    private String holidayName;

    @Schema(description = "List of employees on leave this day")
    private List<LeaveCalendarEntry> entries;

    /**
     * An individual employee's leave entry on a calendar day.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "An employee's leave entry on a specific day")
    public static class LeaveCalendarEntry {

        @Schema(description = "Employee ID", example = "3")
        private Long employeeId;

        @Schema(description = "Employee full name", example = "John Doe")
        private String employeeName;

        @Schema(description = "Leave type", example = "CL")
        private String leaveType;

        @Schema(description = "Whether this is a half-day", example = "false")
        private Boolean isHalfDay;
    }
}
