package com.thdc.sems.domain.employee.specification;

import com.thdc.sems.domain.employee.model.Employee;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Dynamic {@link Specification} builder for filtering employees by any
 * combination of search term, department, designation, status, employment
 * type, and reporting manager. Soft-deleted employees are always excluded.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public final class EmployeeSpecification {

    private EmployeeSpecification() {
        // static factory utility
    }

    /**
     * Builds a Specification from optional filter parameters. Any parameter
     * may be {@code null} or blank and is simply skipped. Invalid enum values
     * for status/employmentType throw {@link IllegalArgumentException} which
     * is converted to a 400 by the global exception handler.
     *
     * @param search         term matched against first/last name, employee code, or email
     * @param departmentId   filter by department
     * @param designationId  filter by designation
     * @param status         filter by employment status
     * @param employmentType filter by employment type
     * @param managerId      filter by reporting manager
     * @return a composed Specification over the given filters
     */
    public static Specification<Employee> withFilters(
            String search, Long departmentId, Long designationId,
            String status, String employmentType, Long managerId) {

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Never include soft-deleted employees
            predicates.add(cb.isFalse(root.get("deleted")));

            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.toLowerCase() + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("firstName")), pattern),
                    cb.like(cb.lower(root.get("lastName")), pattern),
                    cb.like(cb.lower(root.get("employeeCode")), pattern),
                    cb.like(cb.lower(root.get("email")), pattern)
                ));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(root.get("departmentId"), departmentId));
            }
            if (designationId != null) {
                predicates.add(cb.equal(root.get("designationId"), designationId));
            }
            if (StringUtils.hasText(status)) {
                predicates.add(cb.equal(root.get("status"),
                    Employee.EmployeeStatus.valueOf(status.toUpperCase())));
            }
            if (StringUtils.hasText(employmentType)) {
                predicates.add(cb.equal(root.get("employmentType"),
                    Employee.EmploymentType.valueOf(employmentType.toUpperCase())));
            }
            if (managerId != null) {
                predicates.add(cb.equal(root.get("reportingManagerId"), managerId));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
