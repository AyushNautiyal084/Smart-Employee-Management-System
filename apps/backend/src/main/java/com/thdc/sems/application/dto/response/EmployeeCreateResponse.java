package com.thdc.sems.application.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response wrapper for employee creation. Includes the auto-generated
 * temporary password for the login account provisioned alongside the employee.
 * The temporary password is only returned once, on creation.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Response returned when an employee is created, including the provisioned login credentials")
public class EmployeeCreateResponse {

    @Schema(description = "The created employee")
    private EmployeeResponse employee;

    @Schema(description = "Temporary password for the provisioned login account (only returned on creation)")
    private String tempPassword;
}
