package com.thdc.sems.domain.department.service;

import com.thdc.sems.application.dto.request.DepartmentCreateRequest;
import com.thdc.sems.application.dto.response.DepartmentResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import org.springframework.data.domain.Pageable;

/**
 * Service interface for Department operations.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public interface DepartmentService {

    /**
     * Gets all departments, optionally filtered by search term, with pagination.
     *
     * @param search   optional search term matching name or code
     * @param pageable pagination information
     * @return paged response of departments
     */
    PagedResponse<DepartmentResponse> getAllDepartments(String search, Pageable pageable);

    /**
     * Gets a department by ID.
     *
     * @param id the department ID
     * @return the department response
     */
    DepartmentResponse getDepartmentById(Long id);

    /**
     * Creates a new department.
     *
     * @param request the department creation request
     * @return the created department response
     */
    DepartmentResponse createDepartment(DepartmentCreateRequest request);

    /**
     * Updates an existing department.
     *
     * @param id      the department ID
     * @param request the department update request
     * @return the updated department response
     */
    DepartmentResponse updateDepartment(Long id, DepartmentCreateRequest request);

    /**
     * Deactivates a department (soft deactivation via active flag).
     *
     * @param id the department ID
     */
    void deleteDepartment(Long id);

    /**
     * Checks if a department code exists.
     *
     * @param departmentCode the department code
     * @return true if exists
     */
    boolean existsByDepartmentCode(String departmentCode);
}
