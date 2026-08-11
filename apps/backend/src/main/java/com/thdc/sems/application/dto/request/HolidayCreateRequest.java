package com.thdc.sems.application.dto.request;

import com.thdc.sems.domain.leave.model.Holiday;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Request DTO for creating or updating a holiday.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request to create or update a holiday")
public class HolidayCreateRequest {

    @NotBlank(message = "Holiday name is required")
    @Schema(description = "Name of the holiday", example = "Independence Day")
    private String name;

    @NotNull(message = "Holiday date is required")
    @Schema(description = "Date of the holiday", example = "2026-08-15")
    private LocalDate holidayDate;

    @Schema(description = "Type of holiday: PUBLIC, NATIONAL, REGIONAL, OPTIONAL", example = "PUBLIC")
    private Holiday.HolidayType holidayType;

    @Schema(description = "Description of the holiday", example = "National holiday celebrating independence")
    private String description;

    @Schema(description = "Whether this holiday recurs annually", example = "true")
    private Boolean isRecurring;

    @Schema(description = "Year for this holiday entry", example = "2026")
    private Integer year;
}
