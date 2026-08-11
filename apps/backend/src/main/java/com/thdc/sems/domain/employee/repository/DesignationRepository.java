package com.thdc.sems.domain.employee.repository;

import com.thdc.sems.domain.employee.model.Designation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Designation entity.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Repository
public interface DesignationRepository extends JpaRepository<Designation, Long> {

    /**
     * Finds a designation by code.
     *
     * @param designationCode the designation code
     * @return Optional containing the designation
     */
    Optional<Designation> findByDesignationCode(String designationCode);

    /**
     * Finds a designation by name.
     *
     * @param name the designation name
     * @return Optional containing the designation
     */
    Optional<Designation> findByName(String name);

    /**
     * Finds all active designations.
     *
     * @return List of active designations
     */
    @Query("SELECT d FROM Designation d WHERE d.active = true ORDER BY d.name")
    List<Designation> findAllActive();

    /**
     * Finds designations by department.
     *
     * @param departmentId the department ID
     * @return List of designations
     */
    List<Designation> findByDepartmentIdAndActiveTrue(Long departmentId);

    /**
     * Checks if designation code exists.
     *
     * @param designationCode the designation code
     * @return true if designation code exists
     */
    boolean existsByDesignationCode(String designationCode);

    /**
     * Checks if designation name exists.
     *
     * @param name the designation name
     * @return true if designation name exists
     */
    boolean existsByName(String name);

    /**
     * Finds designations whose name or code contains the search term,
     * case-insensitively, with pagination.
     *
     * @param name     search term for name
     * @param code     search term for code
     * @param pageable pagination information
     * @return paged list of matching designations
     */
    Page<Designation> findByNameContainingIgnoreCaseOrDesignationCodeContainingIgnoreCase(
        String name, String code, Pageable pageable);

    /**
     * Finds all active designations with pagination.
     *
     * @param pageable pagination information
     * @return paged list of active designations
     */
    Page<Designation> findByActiveTrue(Pageable pageable);

    /**
     * Finds designations by department with pagination.
     *
     * @param departmentId the department ID
     * @param pageable     pagination information
     * @return paged list of designations
     */
    Page<Designation> findByDepartmentId(Long departmentId, Pageable pageable);

    /**
     * Finds designations in a department, ordered by level.
     *
     * @param departmentId the department ID
     * @return list of designations ordered by level
     */
    List<Designation> findByDepartmentIdOrderByLevelAsc(Long departmentId);
}
