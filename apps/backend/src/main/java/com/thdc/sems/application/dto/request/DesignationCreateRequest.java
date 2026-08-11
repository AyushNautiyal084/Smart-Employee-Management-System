package com.thdc.sems.application.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Request DTO for creating or updating a designation.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request payload for creating or updating a designation")
public class DesignationCreateRequest {

    @NotBlank(message = "Designation code is required")
    @Size(max = 20, message = "Designation code must not exceed 20 characters")
    @Schema(description = "Unique designation code", example = "DES001")
    private String designationCode;

    @NotBlank(message = "Designation name is required")
    @Size(max = 100, message = "Designation name must not exceed 100 characters")
    @Schema(description = "Designation title", example = "Software Engineer")
    private String name;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    @Schema(description = "Optional description of the designation")
    private String description;

    @Schema(description = "Department this designation belongs to")
    private Long departmentId;

    @Size(max = 20, message = "Grade must not exceed 20 characters")
    @Schema(description = "Job grade", example = "L2")
    private String grade;

    @Schema(description = "Job level (numeric)")
    private Integer level;

    @Schema(description = "Minimum salary for this designation")
    private BigDecimal minSalary;

    @Schema(description = "Maximum salary for this designation")
    private BigDecimal maxSalary;

    @Schema(description = "Whether this designation is a managerial role")
    private Boolean isManagerial;
}
