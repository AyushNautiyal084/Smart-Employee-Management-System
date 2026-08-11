package com.thdc.sems.application.controller;

import com.thdc.sems.application.dto.request.HolidayCreateRequest;
import com.thdc.sems.application.dto.response.ApiResponse;
import com.thdc.sems.application.dto.response.HolidayResponse;
import com.thdc.sems.domain.leave.service.HolidayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for holiday operations.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Tag(name = "Holidays", description = "API endpoints for holiday management")
@RestController
@RequestMapping("/api/v1/holidays")
@RequiredArgsConstructor
public class HolidayController {

    private final HolidayService holidayService;

    @Operation(summary = "Get holidays by year", description = "Retrieves holidays for a given year")
    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public ResponseEntity<ApiResponse<List<HolidayResponse>>> getHolidaysByYear(
        @Parameter(description = "Holiday year") @RequestParam(required = false) Integer year) {
        List<HolidayResponse> response = holidayService.getHolidaysByYear(year);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Get all holidays", description = "Retrieves all holidays across years")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/all")
    public ResponseEntity<ApiResponse<List<HolidayResponse>>> getAllHolidays() {
        List<HolidayResponse> response = holidayService.getAllHolidays();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Get holiday by ID", description = "Retrieves a holiday by its ID")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<HolidayResponse>> getHolidayById(@PathVariable Long id) {
        HolidayResponse response = holidayService.getHolidayById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Create a holiday", description = "Creates a new holiday")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @PostMapping
    public ResponseEntity<ApiResponse<HolidayResponse>> createHoliday(
        @Valid @RequestBody HolidayCreateRequest request) {
        HolidayResponse response = holidayService.createHoliday(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Holiday created successfully", response));
    }

    @Operation(summary = "Update a holiday", description = "Updates an existing holiday")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<HolidayResponse>> updateHoliday(
        @PathVariable Long id,
        @Valid @RequestBody HolidayCreateRequest request) {
        HolidayResponse response = holidayService.updateHoliday(id, request);
        return ResponseEntity.ok(ApiResponse.success("Holiday updated successfully", response));
    }

    @Operation(summary = "Delete a holiday", description = "Deactivates a holiday")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteHoliday(@PathVariable Long id) {
        holidayService.deleteHoliday(id);
        return ResponseEntity.ok(ApiResponse.success("Holiday deleted successfully", null));
    }
}
