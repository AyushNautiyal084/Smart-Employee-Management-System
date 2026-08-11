package com.thdc.sems.domain.leave.service;

import com.thdc.sems.application.dto.response.LeaveSummaryReport;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Service interface for leave reports.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public interface LeaveReportService {

    /**
     * Generates a leave summary report per employee for a given year.
     *
     * @param year the report year
     * @return list of leave summary reports
     */
    List<LeaveSummaryReport> getLeaveSummaryReport(Integer year);

    /**
     * Generates a leave summary report for a specific department.
     *
     * @param departmentId the department ID
     * @param year         the report year
     * @return list of leave summary reports
     */
    List<LeaveSummaryReport> getLeaveSummaryByDepartment(Long departmentId, Integer year);

    /**
     * Generates a leave summary report for a specific employee.
     *
     * @param employeeId the employee ID
     * @param year       the report year
     * @return the leave summary report
     */
    LeaveSummaryReport getLeaveSummaryByEmployee(Long employeeId, Integer year);
}
