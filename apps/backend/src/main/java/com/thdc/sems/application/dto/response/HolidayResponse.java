package com.thdc.sems.application.dto.response;

import com.thdc.sems.domain.leave.model.Holiday;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Response DTO for holiday details.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Holiday details")
public class HolidayResponse {

    @Schema(description = "Holiday ID", example = "1")
    private Long id;

    @Schema(description = "Holiday name", example = "Independence Day")
    private String name;

    @Schema(description = "Holiday date", example = "2026-08-15")
    private LocalDate holidayDate;

    @Schema(description = "Holiday type", example = "NATIONAL")
    private Holiday.HolidayType holidayType;

    @Schema(description = "Description")
    private String description;

    @Schema(description = "Whether this holiday recurs annually", example = "true")
    private Boolean isRecurring;

    @Schema(description = "Year", example = "2026")
    private Integer year;

    @Schema(description = "Whether holiday is active", example = "true")
    private Boolean active;
}
