package com.thdc.sems.application.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response DTO for designation data.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Designation response data")
public class DesignationResponse {

    @Schema(description = "Designation ID")
    private Long id;

    @Schema(description = "Unique designation code")
    private String designationCode;

    @Schema(description = "Designation title")
    private String name;

    @Schema(description = "Description")
    private String description;

    @Schema(description = "Department ID")
    private Long departmentId;

    @Schema(description = "Job grade")
    private String grade;

    @Schema(description = "Job level")
    private Integer level;

    @Schema(description = "Minimum salary")
    private BigDecimal minSalary;

    @Schema(description = "Maximum salary")
    private BigDecimal maxSalary;

    @Schema(description = "Whether active")
    private Boolean active;

    @Schema(description = "Whether this is a managerial role")
    private Boolean isManagerial;

    @Schema(description = "Creation timestamp")
    private LocalDateTime createdAt;

    @Schema(description = "Last update timestamp")
    private LocalDateTime updatedAt;
}
