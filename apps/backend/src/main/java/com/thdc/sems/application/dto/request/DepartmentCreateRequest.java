package com.thdc.sems.application.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for creating or updating a department.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload for creating or updating a department")
public class DepartmentCreateRequest {

    @NotBlank(message = "Department code is required")
    @Size(max = 20, message = "Department code must not exceed 20 characters")
    @Schema(description = "Unique department code", example = "DEPT001")
    private String departmentCode;

    @NotBlank(message = "Department name is required")
    @Size(max = 100, message = "Department name must not exceed 100 characters")
    @Schema(description = "Department name", example = "Engineering")
    private String name;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    @Schema(description = "Optional department description")
    private String description;

    @Schema(description = "Parent department ID (for sub-departments)")
    private Long parentDepartmentId;

    @Schema(description = "Department head employee ID")
    private Long departmentHeadId;

    @Size(max = 100, message = "Location must not exceed 100 characters")
    @Schema(description = "Physical location of the department")
    private String location;

    @Size(max = 20, message = "Cost center must not exceed 20 characters")
    @Schema(description = "Cost center code")
    private String costCenter;
}
