package com.thdc.sems.domain.leave.service;

import com.thdc.sems.application.dto.request.LeaveActionRequest;
import com.thdc.sems.application.dto.request.LeaveRequestCreateRequest;
import com.thdc.sems.application.dto.response.LeaveBalanceResponse;
import com.thdc.sems.application.dto.response.LeaveCalendarDay;
import com.thdc.sems.application.dto.response.LeaveRequestResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

/**
 * Service interface for leave request operations.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public interface LeaveRequestService {

    /**
     * Creates a new leave request for the current user.
     *
     * @param request the leave request details
     * @return the created leave request
     */
    LeaveRequestResponse createLeaveRequest(LeaveRequestCreateRequest request);

    /**
     * Retrieves leave requests for the current user.
     *
     * @param pageable pagination information
     * @return paged leave requests
     */
    PagedResponse<LeaveRequestResponse> getMyLeaves(Pageable pageable);

    /**
     * Retrieves leave requests for employees reporting to the current user.
     *
     * @param pageable pagination information
     * @return paged team leave requests
     */
    PagedResponse<LeaveRequestResponse> getTeamLeaves(Pageable pageable);

    /**
     * Retrieves pending leave requests requiring approval by the current user.
     *
     * @param pageable pagination information
     * @return paged pending approvals
     */
    PagedResponse<LeaveRequestResponse> getPendingApprovals(Pageable pageable);

    /**
     * Approves a leave request.
     *
     * @param leaveRequestId the leave request ID
     * @param request        the approval details
     * @return the approved leave request
     */
    LeaveRequestResponse approveLeave(Long leaveRequestId, LeaveActionRequest request);

    /**
     * Rejects a leave request.
     *
     * @param leaveRequestId the leave request ID
     * @param request        the rejection details
     * @return the rejected leave request
     */
    LeaveRequestResponse rejectLeave(Long leaveRequestId, LeaveActionRequest request);

    /**
     * Cancels a leave request (employee cancels own PENDING request).
     *
     * @param leaveRequestId the leave request ID
     * @param reason         the cancellation reason
     * @return the cancelled leave request
     */
    LeaveRequestResponse cancelLeave(Long leaveRequestId, String reason);

    /**
     * Retrieves leave balance for the current user for a given year.
     *
     * @param year the leave year
     * @return list of leave balances
     */
    List<LeaveBalanceResponse> getLeaveBalance(Integer year);

    /**
     * Retrieves the leave calendar for a given month.
     *
     * @param month the month (1-12)
     * @param year  the year
     * @return list of calendar days
     */
    List<LeaveCalendarDay> getLeaveCalendar(int month, int year);
}
