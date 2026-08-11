package com.thdc.sems.application.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for approving or rejecting a leave request.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request to approve or reject a leave application")
public class LeaveActionRequest {

    @Schema(description = "Remarks for approval (optional)", example = "Approved, enjoy your leave")
    private String approvalRemarks;

    @Schema(description = "Reason for rejection (required when rejecting)", example = "Team event that day")
    private String rejectionReason;
}
