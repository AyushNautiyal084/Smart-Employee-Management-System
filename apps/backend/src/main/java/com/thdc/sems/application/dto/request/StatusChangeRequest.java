package com.thdc.sems.application.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for changing an employee's status.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request to change an employee's employment status")
public class StatusChangeRequest {

    @NotBlank(message = "Status is required")
    @Schema(description = "New status value (ACTIVE, INACTIVE, ON_LEAVE, SUSPENDED, TERMINATED, RESIGNED)")
    private String status;

    @Schema(description = "Optional reason for the status change")
    private String reason;
}
