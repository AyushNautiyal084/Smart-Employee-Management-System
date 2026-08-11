package com.thdc.sems.application.controller;

import com.thdc.sems.application.dto.request.DesignationCreateRequest;
import com.thdc.sems.application.dto.response.ApiResponse;
import com.thdc.sems.application.dto.response.DesignationResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import com.thdc.sems.domain.designation.service.DesignationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller for Designation operations.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Tag(name = "Designations", description = "API endpoints for designation management")
@RestController
@RequestMapping("/api/v1/designations")
@RequiredArgsConstructor
public class DesignationController {

    private final DesignationService designationService;

    @Operation(summary = "Create a new designation", description = "Creates a new designation")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @PostMapping
    public ResponseEntity<ApiResponse<DesignationResponse>> createDesignation(
        @Valid @RequestBody DesignationCreateRequest request) {
        DesignationResponse response = designationService.createDesignation(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Designation created successfully", response));
    }

    @Operation(summary = "Update a designation", description = "Updates an existing designation")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<DesignationResponse>> updateDesignation(
        @PathVariable Long id,
        @Valid @RequestBody DesignationCreateRequest request) {
        DesignationResponse response = designationService.updateDesignation(id, request);
        return ResponseEntity.ok(ApiResponse.success("Designation updated successfully", response));
    }

    @Operation(summary = "Get all designations", description = "Retrieves designations with optional search and pagination")
    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<DesignationResponse>>> getAllDesignations(
        @Parameter(description = "Search by name or code")
        @RequestParam(required = false) String search,
        @Parameter(description = "Page number (0-based)") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "20") int size,
        @Parameter(description = "Sort by field") @RequestParam(defaultValue = "name") String sortBy,
        @Parameter(description = "Sort direction") @RequestParam(defaultValue = "asc") String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        PagedResponse<DesignationResponse> response = designationService.getAllDesignations(search, pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Get designation by ID", description = "Retrieves a designation by its ID")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DesignationResponse>> getDesignationById(@PathVariable Long id) {
        DesignationResponse response = designationService.getDesignationById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Deactivate designation", description = "Deactivates a designation")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteDesignation(@PathVariable Long id) {
        designationService.deleteDesignation(id);
        return ResponseEntity.ok(ApiResponse.success("Designation deactivated successfully", null));
    }

    @Operation(summary = "Check designation code existence", description = "Checks if a designation code exists")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/exists/code/{designationCode}")
    public ResponseEntity<ApiResponse<Boolean>> checkDesignationCodeExists(@PathVariable String designationCode) {
        boolean exists = designationService.existsByDesignationCode(designationCode);
        return ResponseEntity.ok(ApiResponse.success(exists));
    }
}
