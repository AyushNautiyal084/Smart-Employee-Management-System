package com.thdc.sems.domain.attendance.service;

import com.thdc.sems.application.dto.request.AttendanceCreateRequest;
import com.thdc.sems.application.dto.response.AttendanceAnalyticsResponse;
import com.thdc.sems.application.dto.response.AttendanceResponse;
import com.thdc.sems.application.dto.response.AttendanceSummaryResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import com.thdc.sems.infrastructure.security.CustomUserDetails;

import java.time.LocalDate;

/**
 * Service interface for attendance tracking and analytics.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public interface AttendanceService {

    /**
     * Returns paginated, role-scoped attendance records.
     */
    PagedResponse<AttendanceResponse> getAttendances(int page, int size,
                                                      LocalDate date, String status,
                                                      CustomUserDetails principal);

    /**
     * Records a check-in or check-out for the current employee.
     */
    AttendanceResponse createAttendance(AttendanceCreateRequest request,
                                        CustomUserDetails principal);

    /**
     * Personal attendance summary for a date range.
     */
    AttendanceSummaryResponse getMySummary(LocalDate from, LocalDate to,
                                           CustomUserDetails principal);

    /**
     * Role-aware attendance analytics (daily series + status breakdown).
     */
    AttendanceAnalyticsResponse getAnalytics(LocalDate from, LocalDate to,
                                              CustomUserDetails principal);
}
