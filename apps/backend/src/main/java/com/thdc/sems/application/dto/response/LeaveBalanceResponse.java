package com.thdc.sems.application.dto.response;

import com.thdc.sems.domain.leave.model.LeaveRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for employee leave balance by leave type.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Leave balance for a specific leave type")
public class LeaveBalanceResponse {

    @Schema(description = "Leave type enum", example = "CL")
    private LeaveRequest.LeaveType leaveType;

    @Schema(description = "Leave type display name", example = "Casual Leave")
    private String leaveTypeName;

    @Schema(description = "Opening balance at start of year", example = "12")
    private Integer openingBalance;

    @Schema(description = "Additional credited days", example = "0")
    private Integer credited;

    @Schema(description = "Used (approved) days", example = "5")
    private Integer used;

    @Schema(description = "Pending days (awaiting approval)", example = "2")
    private Integer pending;

    @Schema(description = "Available days (opening + credited - used - pending)", example = "5")
    private Integer available;

    @Schema(description = "Days carried forward from previous year", example = "0")
    private Integer carriedForward;

    @Schema(description = "Year", example = "2026")
    private Integer year;
}
