package com.thdc.sems.domain.employee.repository;

import com.thdc.sems.domain.employee.model.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Department entity.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Repository
public interface DepartmentRepository extends JpaRepository<Department, Long> {

    /**
     * Finds a department by code.
     *
     * @param departmentCode the department code
     * @return Optional containing the department
     */
    Optional<Department> findByDepartmentCode(String departmentCode);

    /**
     * Finds a department by name.
     *
     * @param name the department name
     * @return Optional containing the department
     */
    Optional<Department> findByName(String name);

    /**
     * Finds all active departments.
     *
     * @return List of active departments
     */
    @Query("SELECT d FROM Department d WHERE d.active = true ORDER BY d.name")
    List<Department> findAllActive();

    /**
     * Finds departments by parent department.
     *
     * @param parentDepartmentId the parent department ID
     * @return List of child departments
     */
    List<Department> findByParentDepartmentId(Long parentDepartmentId);

    /**
     * Checks if department code exists.
     *
     * @param departmentCode the department code
     * @return true if department code exists
     */
    boolean existsByDepartmentCode(String departmentCode);
}
