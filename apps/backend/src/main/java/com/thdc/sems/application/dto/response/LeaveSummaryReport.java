package com.thdc.sems.application.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Response DTO for leave summary report per employee.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Leave summary report for an employee")
public class LeaveSummaryReport {

    @Schema(description = "Employee ID", example = "3")
    private Long employeeId;

    @Schema(description = "Employee code", example = "EMP003")
    private String employeeCode;

    @Schema(description = "Employee full name", example = "John Doe")
    private String employeeName;

    @Schema(description = "Department name", example = "Engineering")
    private String departmentName;

    @Schema(description = "Map of leave type to total used days", example = "{\"CL\": 5, \"SL\": 2, \"PL\": 3}")
    private Map<String, Integer> usedByType;

    @Schema(description = "Total approved leave days", example = "10")
    private int totalApproved;

    @Schema(description = "Total pending leave days", example = "2")
    private int totalPending;

    @Schema(description = "Report year", example = "2026")
    private int year;
}
