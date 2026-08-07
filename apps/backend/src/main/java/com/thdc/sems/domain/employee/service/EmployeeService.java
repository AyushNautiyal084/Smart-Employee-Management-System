package com.thdc.sems.domain.employee.service;

import com.thdc.sems.application.dto.request.EmployeeCreateRequest;
import com.thdc.sems.application.dto.response.EmployeeResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Service interface for Employee operations.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public interface EmployeeService {

    /**
     * Creates a new employee.
     *
     * @param request the employee creation request
     * @return the created employee response
     */
    EmployeeResponse createEmployee(EmployeeCreateRequest request);

    /**
     * Updates an existing employee.
     *
     * @param id the employee ID
     * @param request the employee update request
     * @return the updated employee response
     */
    EmployeeResponse updateEmployee(Long id, EmployeeCreateRequest request);

    /**
     * Gets an employee by ID.
     *
     * @param id the employee ID
     * @return the employee response
     */
    EmployeeResponse getEmployeeById(Long id);

    /**
     * Gets an employee by employee code.
     *
     * @param employeeCode the employee code
     * @return the employee response
     */
    EmployeeResponse getEmployeeByCode(String employeeCode);

    /**
     * Gets all employees with pagination.
     *
     * @param pageable pagination information
     * @return paged response of employees
     */
    PagedResponse<EmployeeResponse> getAllEmployees(Pageable pageable);

    /**
     * Searches employees by name or code.
     *
     * @param searchTerm the search term
     * @param pageable pagination information
     * @return paged response of matching employees
     */
    PagedResponse<EmployeeResponse> searchEmployees(String searchTerm, Pageable pageable);

    /**
     * Gets employees by department.
     *
     * @param departmentId the department ID
     * @param pageable pagination information
     * @return paged response of employees
     */
    PagedResponse<EmployeeResponse> getEmployeesByDepartment(Long departmentId, Pageable pageable);

    /**
     * Gets employees by status.
     *
     * @param status the employee status
     * @param pageable pagination information
     * @return paged response of employees
     */
    PagedResponse<EmployeeResponse> getEmployeesByStatus(String status, Pageable pageable);

    /**
     * Deactivates an employee.
     *
     * @param id the employee ID
     */
    void deactivateEmployee(Long id);

    /**
     * Reactivates an employee.
     *
     * @param id the employee ID
     */
    void reactivateEmployee(Long id);

    /**
     * Deletes an employee (soft delete).
     *
     * @param id the employee ID
     */
    void deleteEmployee(Long id);

    /**
     * Gets employees reporting to a manager.
     *
     * @param managerId the manager ID
     * @return list of employees
     */
    List<EmployeeResponse> getEmployeesByManager(Long managerId);

    /**
     * Checks if employee code exists.
     *
     * @param employeeCode the employee code
     * @return true if exists
     */
    boolean existsByEmployeeCode(String employeeCode);

    /**
     * Checks if email exists.
     *
     * @param email the email address
     * @return true if exists
     */
    boolean existsByEmail(String email);
}
