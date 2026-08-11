package com.thdc.sems.application.dto.request;

import com.thdc.sems.domain.leave.model.LeaveRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Request DTO for creating a leave application.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request to apply for leave")
public class LeaveRequestCreateRequest {

    @NotNull(message = "Leave type is required")
    @Schema(description = "Type of leave (CL, PL, SL, EL, ML, LWP, RH, OPTIONAL)", example = "CL")
    private LeaveRequest.LeaveType leaveTypeId;

    @NotNull(message = "Start date is required")
    @Schema(description = "Leave start date", example = "2026-08-10")
    private LocalDate startDate;

    @NotNull(message = "End date is required")
    @Schema(description = "Leave end date", example = "2026-08-12")
    private LocalDate endDate;

    @Schema(description = "Reason for leave application", example = "Family function")
    private String reason;

    @Schema(description = "Whether this is a half-day leave", example = "false")
    private Boolean isHalfDay;

    @Schema(description = "Half-day type: FIRST_HALF or SECOND_HALF", example = "FIRST_HALF")
    private String halfDayType;

    @Schema(description = "Contact number during leave", example = "+91-9876543210")
    private String contactNumber;

    @Schema(description = "Address during leave period", example = "Home address")
    private String addressDuringLeave;
}
