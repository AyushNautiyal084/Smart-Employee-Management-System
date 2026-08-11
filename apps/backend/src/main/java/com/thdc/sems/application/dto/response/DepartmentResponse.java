package com.thdc.sems.application.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Response DTO for department data.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Department response data")
public class DepartmentResponse {

    @Schema(description = "Department ID")
    private Long id;

    @Schema(description = "Unique department code")
    private String departmentCode;

    @Schema(description = "Department name")
    private String name;

    @Schema(description = "Department description")
    private String description;

    @Schema(description = "Parent department ID")
    private Long parentDepartmentId;

    @Schema(description = "Department head employee ID")
    private Long departmentHeadId;

    @Schema(description = "Physical location")
    private String location;

    @Schema(description = "Cost center code")
    private String costCenter;

    @Schema(description = "Whether the department is active")
    private Boolean active;

    @Schema(description = "Number of employees in this department")
    private Integer employeeCount;

    @Schema(description = "Creation timestamp")
    private LocalDateTime createdAt;

    @Schema(description = "Last update timestamp")
    private LocalDateTime updatedAt;
}
