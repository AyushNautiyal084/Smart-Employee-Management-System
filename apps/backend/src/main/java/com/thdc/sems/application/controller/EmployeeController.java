package com.thdc.sems.application.controller;

import com.thdc.sems.application.dto.request.EmployeeCreateRequest;
import com.thdc.sems.application.dto.response.ApiResponse;
import com.thdc.sems.application.dto.response.EmployeeResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import com.thdc.sems.domain.employee.service.EmployeeService;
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
 * REST Controller for Employee operations.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Tag(name = "Employees", description = "API endpoints for employee management")
@RestController
@RequestMapping("/api/v1/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService employeeService;

    @Operation(summary = "Create a new employee", description = "Creates a new employee in the system")
    @PreAuthorize("hasAuthority('EMPLOYEE:CREATE') or hasRole('ADMIN') or hasRole('HR')")
    @PostMapping
    public ResponseEntity<ApiResponse<EmployeeResponse>> createEmployee(
        @Valid @RequestBody EmployeeCreateRequest request) {
        EmployeeResponse response = employeeService.createEmployee(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Employee created successfully", response));
    }

    @Operation(summary = "Update an employee", description = "Updates an existing employee's details")
    @PreAuthorize("hasAuthority('EMPLOYEE:UPDATE') or hasRole('ADMIN') or hasRole('HR')")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<EmployeeResponse>> updateEmployee(
        @PathVariable Long id,
        @Valid @RequestBody EmployeeCreateRequest request) {
        EmployeeResponse response = employeeService.updateEmployee(id, request);
        return ResponseEntity.ok(ApiResponse.success("Employee updated successfully", response));
    }

    @Operation(summary = "Get employee by ID", description = "Retrieves an employee by their ID")
    @PreAuthorize("hasAuthority('EMPLOYEE:READ') or hasRole('ADMIN') or hasRole('HR')")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<EmployeeResponse>> getEmployeeById(@PathVariable Long id) {
        EmployeeResponse response = employeeService.getEmployeeById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Get employee by code", description = "Retrieves an employee by their employee code")
    @PreAuthorize("hasAuthority('EMPLOYEE:READ') or hasRole('ADMIN') or hasRole('HR')")
    @GetMapping("/code/{employeeCode}")
    public ResponseEntity<ApiResponse<EmployeeResponse>> getEmployeeByCode(
        @PathVariable String employeeCode) {
        EmployeeResponse response = employeeService.getEmployeeByCode(employeeCode);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Get all employees", description = "Retrieves all employees with pagination")
    @PreAuthorize("hasAuthority('EMPLOYEE:READ') or hasRole('ADMIN') or hasRole('HR')")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<EmployeeResponse>>> getAllEmployees(
        @Parameter(description = "Page number (0-based)") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "20") int size,
        @Parameter(description = "Sort by field") @RequestParam(defaultValue = "id") String sortBy,
        @Parameter(description = "Sort direction") @RequestParam(defaultValue = "asc") String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);
        PagedResponse<EmployeeResponse> response = employeeService.getAllEmployees(pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Search employees", description = "Searches employees by name or code")
    @PreAuthorize("hasAuthority('EMPLOYEE:READ') or hasRole('ADMIN') or hasRole('HR')")
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<PagedResponse<EmployeeResponse>>> searchEmployees(
        @Parameter(description = "Search term") @RequestParam String searchTerm,
        @Parameter(description = "Page number") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        PagedResponse<EmployeeResponse> response = employeeService.searchEmployees(searchTerm, pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Get employees by department", description = "Retrieves employees by department")
    @PreAuthorize("hasAuthority('EMPLOYEE:READ') or hasRole('ADMIN') or hasRole('HR')")
    @GetMapping("/department/{departmentId}")
    public ResponseEntity<ApiResponse<PagedResponse<EmployeeResponse>>> getEmployeesByDepartment(
        @PathVariable Long departmentId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        PagedResponse<EmployeeResponse> response = employeeService.getEmployeesByDepartment(departmentId, pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Get employees by status", description = "Retrieves employees by status")
    @PreAuthorize("hasAuthority('EMPLOYEE:READ') or hasRole('ADMIN') or hasRole('HR')")
    @GetMapping("/status/{status}")
    public ResponseEntity<ApiResponse<PagedResponse<EmployeeResponse>>> getEmployeesByStatus(
        @PathVariable String status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        PagedResponse<EmployeeResponse> response = employeeService.getEmployeesByStatus(status, pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Deactivate employee", description = "Deactivates an employee")
    @PreAuthorize("hasAuthority('EMPLOYEE:UPDATE') or hasRole('ADMIN')")
    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<ApiResponse<Void>> deactivateEmployee(@PathVariable Long id) {
        employeeService.deactivateEmployee(id);
        return ResponseEntity.ok(ApiResponse.success("Employee deactivated successfully", null));
    }

    @Operation(summary = "Reactivate employee", description = "Reactivates a deactivated employee")
    @PreAuthorize("hasAuthority('EMPLOYEE:UPDATE') or hasRole('ADMIN')")
    @PatchMapping("/{id}/reactivate")
    public ResponseEntity<ApiResponse<Void>> reactivateEmployee(@PathVariable Long id) {
        employeeService.reactivateEmployee(id);
        return ResponseEntity.ok(ApiResponse.success("Employee reactivated successfully", null));
    }

    @Operation(summary = "Delete employee", description = "Soft deletes an employee")
    @PreAuthorize("hasAuthority('EMPLOYEE:DELETE') or hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteEmployee(@PathVariable Long id) {
        employeeService.deleteEmployee(id);
        return ResponseEntity.ok(ApiResponse.success("Employee deleted successfully", null));
    }

    @Operation(summary = "Get team members", description = "Gets employees reporting to a manager")
    @PreAuthorize("hasAuthority('EMPLOYEE:READ') or hasRole('ADMIN') or hasRole('MANAGER')")
    @GetMapping("/manager/{managerId}")
    public ResponseEntity<ApiResponse<java.util.List<EmployeeResponse>>> getEmployeesByManager(
        @PathVariable Long managerId) {
        java.util.List<EmployeeResponse> response = employeeService.getEmployeesByManager(managerId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Check employee code existence", description = "Checks if an employee code exists")
    @GetMapping("/exists/code/{employeeCode}")
    public ResponseEntity<ApiResponse<Boolean>> checkEmployeeCodeExists(@PathVariable String employeeCode) {
        boolean exists = employeeService.existsByEmployeeCode(employeeCode);
        return ResponseEntity.ok(ApiResponse.success(exists));
    }

    @Operation(summary = "Check email existence", description = "Checks if an email exists")
    @GetMapping("/exists/email/{email}")
    public ResponseEntity<ApiResponse<Boolean>> checkEmailExists(@PathVariable String email) {
        boolean exists = employeeService.existsByEmail(email);
        return ResponseEntity.ok(ApiResponse.success(exists));
    }
}
