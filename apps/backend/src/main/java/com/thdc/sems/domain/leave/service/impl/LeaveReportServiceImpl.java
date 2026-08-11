package com.thdc.sems.domain.leave.service.impl;

import com.thdc.sems.application.dto.response.LeaveSummaryReport;
import com.thdc.sems.domain.common.exception.EntityNotFoundException;
import com.thdc.sems.domain.employee.model.Department;
import com.thdc.sems.domain.employee.model.Employee;
import com.thdc.sems.domain.employee.repository.DepartmentRepository;
import com.thdc.sems.domain.employee.repository.EmployeeRepository;
import com.thdc.sems.domain.leave.model.LeaveRequest;
import com.thdc.sems.domain.leave.repository.LeaveRequestRepository;
import com.thdc.sems.domain.leave.service.LeaveReportService;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Implementation of LeaveReportService producing aggregated leave reports.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LeaveReportServiceImpl implements LeaveReportService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;

    @Override
    public List<LeaveSummaryReport> getLeaveSummaryReport(Integer year) {
        int reportYear = year != null ? year : LocalDate.now().getYear();
        List<LeaveRequest> leaves = leaveRequestRepository.findAll(
            byYearAndStatus(reportYear, null, null));
        return aggregateByEmployee(leaves, reportYear, null);
    }

    @Override
    public List<LeaveSummaryReport> getLeaveSummaryByDepartment(Long departmentId, Integer year) {
        int reportYear = year != null ? year : LocalDate.now().getYear();
        List<LeaveRequest> leaves = leaveRequestRepository.findAll(
            byYearAndStatus(reportYear, null, departmentId));
        return aggregateByEmployee(leaves, reportYear, departmentId);
    }

    @Override
    public LeaveSummaryReport getLeaveSummaryByEmployee(Long employeeId, Integer year) {
        int reportYear = year != null ? year : LocalDate.now().getYear();
        Employee employee = employeeRepository.findById(employeeId)
            .orElseThrow(() -> new EntityNotFoundException("Employee", employeeId));
        List<LeaveRequest> leaves = leaveRequestRepository.findAll(
            byYearAndStatus(reportYear, employeeId, null));
        List<LeaveSummaryReport> reports = aggregateByEmployee(leaves, reportYear, employee.getDepartmentId());
        return reports.stream()
            .filter(r -> r.getEmployeeId().equals(employeeId))
            .findFirst()
            .orElseGet(() -> buildSummary(employee, Map.of(), 0, 0, reportYear));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private Specification<LeaveRequest> byYearAndStatus(int year, Long employeeId, Long departmentId) {
        List<Long> departmentEmployeeIds = null;
        if (departmentId != null) {
            departmentEmployeeIds = employeeRepository
                .findByDepartmentIdAndDeletedFalse(departmentId, org.springframework.data.domain.Pageable.unpaged())
                .getContent().stream().map(Employee::getId).collect(Collectors.toList());
            if (departmentEmployeeIds.isEmpty()) {
                departmentEmployeeIds = List.of(-1L); // sentinel: no employees in department
            }
        }
        List<Long> employeeIds = departmentEmployeeIds;

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            LocalDate start = LocalDate.of(year, 1, 1);
            LocalDate end = LocalDate.of(year, 12, 31);
            predicates.add(cb.between(root.get("startDate"), start, end));
            predicates.add(root.get("status").in(LeaveRequest.LeaveStatus.APPROVED,
                LeaveRequest.LeaveStatus.PENDING));
            if (employeeId != null) {
                predicates.add(cb.equal(root.get("employeeId"), employeeId));
            }
            if (employeeIds != null) {
                predicates.add(root.get("employeeId").in(employeeIds));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private List<LeaveSummaryReport> aggregateByEmployee(List<LeaveRequest> leaves, int year, Long departmentFilter) {
        // Only aggregate for the employees actually in scope.
        Map<Long, List<LeaveRequest>> byEmployee = leaves.stream()
            .collect(Collectors.groupingBy(LeaveRequest::getEmployeeId, LinkedHashMap::new, Collectors.toList()));

        List<LeaveSummaryReport> reports = new ArrayList<>();
        for (Map.Entry<Long, List<LeaveRequest>> entry : byEmployee.entrySet()) {
            Long employeeId = entry.getKey();
            Employee employee = employeeRepository.findById(employeeId).orElse(null);
            if (employee == null) {
                continue;
            }
            if (departmentFilter != null && !departmentFilter.equals(employee.getDepartmentId())) {
                continue;
            }
            reports.add(aggregate(entry.getValue(), employee, year));
        }
        reports.sort((a, b) -> a.getEmployeeName().compareToIgnoreCase(b.getEmployeeName()));
        return reports;
    }

    private LeaveSummaryReport aggregate(List<LeaveRequest> leaves, Employee employee, int year) {
        Map<String, Integer> usedByType = new LinkedHashMap<>();
        int totalApproved = 0;
        int totalPending = 0;

        for (LeaveRequest lr : leaves) {
            if (lr.getStatus() == LeaveRequest.LeaveStatus.APPROVED) {
                usedByType.merge(lr.getLeaveType().name(), lr.getTotalDays(), Integer::sum);
                totalApproved += lr.getTotalDays();
            } else {
                totalPending += lr.getTotalDays();
            }
        }
        return buildSummary(employee, usedByType, totalApproved, totalPending, year);
    }

    private LeaveSummaryReport buildSummary(Employee employee, Map<String, Integer> usedByType,
                                            int totalApproved, int totalPending, int year) {
        String departmentName = employee.getDepartmentId() != null
            ? departmentRepository.findById(employee.getDepartmentId())
                .map(Department::getName).orElse(null)
            : null;
        return LeaveSummaryReport.builder()
            .employeeId(employee.getId())
            .employeeCode(employee.getEmployeeCode())
            .employeeName(employee.getFullName())
            .departmentName(departmentName)
            .usedByType(usedByType)
            .totalApproved(totalApproved)
            .totalPending(totalPending)
            .year(year)
            .build();
    }
}
