package com.thdc.sems.domain.employee.repository;

import com.thdc.sems.domain.employee.model.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Employee entity.
 * Provides comprehensive query capabilities with pagination and filtering.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {

    /**
     * Finds an employee by employee code.
     *
     * @param employeeCode the employee code
     * @return Optional containing the employee
     */
    Optional<Employee> findByEmployeeCode(String employeeCode);

    /**
     * Finds an employee by email.
     *
     * @param email the email address
     * @return Optional containing the employee
     */
    Optional<Employee> findByEmail(String email);

    /**
     * Finds employees by department ID.
     *
     * @param departmentId the department ID
     * @param pageable pagination information
     * @return Page of employees
     */
    Page<Employee> findByDepartmentIdAndDeletedFalse(Long departmentId, Pageable pageable);

    /**
     * Finds employees by status.
     *
     * @param status the employee status
     * @param pageable pagination information
     * @return Page of employees
     */
    Page<Employee> findByStatusAndDeletedFalse(Employee.EmployeeStatus status, Pageable pageable);

    /**
     * Finds employees by reporting manager.
     *
     * @param managerId the manager ID
     * @return List of employees reporting to the manager
     */
    List<Employee> findByReportingManagerIdAndDeletedFalse(Long managerId);

    /**
     * Finds all non-deleted employees.
     *
     * @param pageable pagination information
     * @return Page of non-deleted employees
     */
    Page<Employee> findByDeletedFalse(Pageable pageable);

    /**
     * Finds potential managers — non-deleted employees who have people reporting
     * to them, or who hold a managerial designation.
     *
     * @param pageable pagination information
     * @return Page of potential managers
     */
    @Query("SELECT DISTINCT e FROM Employee e WHERE e.deleted = false AND (" +
           "e.id IN (SELECT DISTINCT emp.reportingManagerId FROM Employee emp " +
           "           WHERE emp.reportingManagerId IS NOT NULL AND emp.deleted = false) OR " +
           "e.designationId IN (SELECT d.id FROM Designation d WHERE d.isManagerial = true))")
    Page<Employee> findPotentialManagers(Pageable pageable);

    /**
     * Searches employees by name containing the search term.
     *
     * @param searchTerm the search term
     * @param pageable pagination information
     * @return Page of matching employees
     */
    @Query("SELECT e FROM Employee e WHERE " +
           "(LOWER(e.firstName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(e.lastName) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
           "LOWER(e.employeeCode) LIKE LOWER(CONCAT('%', :searchTerm, '%'))) AND " +
           "e.deleted = false")
    Page<Employee> searchEmployees(@Param("searchTerm") String searchTerm, Pageable pageable);

    /**
     * Counts employees by department.
     *
     * @param departmentId the department ID
     * @return count of employees in the department
     */
    long countByDepartmentIdAndDeletedFalse(Long departmentId);

    /**
     * Finds employees with face recognition registered.
     *
     * @return List of employees with face registered
     */
    @Query("SELECT e FROM Employee e WHERE e.faceRegistered = true AND e.deleted = false")
    List<Employee> findEmployeesWithFaceRegistered();

    /**
     * Finds employees by date of joining range.
     *
     * @param startDate start date
     * @param endDate end date
     * @param pageable pagination information
     * @return Page of employees
     */
    Page<Employee> findByDateOfJoiningBetweenAndDeletedFalse(LocalDate startDate, LocalDate endDate, Pageable pageable);

    /**
     * Checks if employee code exists.
     *
     * @param employeeCode the employee code
     * @return true if employee code exists
     */
    boolean existsByEmployeeCode(String employeeCode);

    /**
     * Checks if email exists.
     *
     * @param email the email address
     * @return true if email exists
     */
    boolean existsByEmail(String email);

    /**
     * Finds all department IDs for employees.
     *
     * @return List of distinct department IDs
     */
    @Query("SELECT DISTINCT e.departmentId FROM Employee e WHERE e.departmentId IS NOT NULL AND e.deleted = false")
    List<Long> findAllDepartmentIds();
}
