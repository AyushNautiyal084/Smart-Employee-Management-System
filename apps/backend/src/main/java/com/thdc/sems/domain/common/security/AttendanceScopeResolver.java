package com.thdc.sems.domain.common.security;

import com.thdc.sems.domain.employee.model.Employee;
import com.thdc.sems.domain.employee.repository.EmployeeRepository;
import com.thdc.sems.infrastructure.security.CustomUserDetails;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Resolves data-access scope for attendance/dashboard queries
 * based on the caller's role.
 *
 * ORG  → entire organization (ADMIN, HR, SUPER_ADMIN)
 * TEAM → manager's direct reports
 * SELF → the caller's own records
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Component
@RequiredArgsConstructor
public class AttendanceScopeResolver {

    private final EmployeeRepository employeeRepository;

    public enum ScopeType { ORG, TEAM, SELF }

    @Getter
    @AllArgsConstructor
    public static class Scope {
        private final ScopeType type;
        private final Long selfEmployeeId;
        private final List<Long> teamEmployeeIds;
    }

    /**
     * Resolves the scope for the given principal.
     */
    public Scope resolve(CustomUserDetails principal) {
        if (principal == null) {
            return new Scope(ScopeType.SELF, null, List.of());
        }
        if (principal.hasRole("ADMIN") || principal.hasRole("HR") || principal.hasRole("SUPER_ADMIN")) {
            return new Scope(ScopeType.ORG, null, List.of());
        }
        if (principal.hasRole("MANAGER")) {
            List<Long> team = teamEmployeeIds(principal.getEmployeeId());
            return new Scope(ScopeType.TEAM, principal.getEmployeeId(), team);
        }
        return new Scope(ScopeType.SELF, principal.getEmployeeId(), List.of());
    }

    /**
     * Returns IDs of direct reports for the given manager employee ID.
     */
    public List<Long> teamEmployeeIds(Long managerEmployeeId) {
        if (managerEmployeeId == null) {
            return List.of();
        }
        return employeeRepository.findByReportingManagerIdAndDeletedFalse(managerEmployeeId).stream()
            .map(Employee::getId)
            .toList();
    }
}
