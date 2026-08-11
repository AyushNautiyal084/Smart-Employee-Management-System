package com.thdc.sems.application.controller;

import com.thdc.sems.application.dto.request.LeaveActionRequest;
import com.thdc.sems.application.dto.request.LeaveRequestCreateRequest;
import com.thdc.sems.application.dto.response.ApiResponse;
import com.thdc.sems.application.dto.response.LeaveBalanceResponse;
import com.thdc.sems.application.dto.response.LeaveCalendarDay;
import com.thdc.sems.application.dto.response.LeaveRequestResponse;
import com.thdc.sems.application.dto.response.PagedResponse;
import com.thdc.sems.domain.leave.service.LeaveRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for leave request operations.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Tag(name = "Leave Requests", description = "API endpoints for leave management")
@RestController
@RequestMapping("/api/v1/leave/requests")
@RequiredArgsConstructor
public class LeaveRequestController {

    private final LeaveRequestService leaveRequestService;

    @Operation(summary = "Apply for leave", description = "Creates a new leave request for the authenticated user")
    @PostMapping
    public ResponseEntity<ApiResponse<LeaveRequestResponse>> createLeaveRequest(
        @Valid @RequestBody LeaveRequestCreateRequest request) {
        LeaveRequestResponse response = leaveRequestService.createLeaveRequest(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Leave request submitted successfully", response));
    }

    @Operation(summary = "Get my leaves", description = "Retrieves leave requests of the authenticated user")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<LeaveRequestResponse>>> getMyLeaves(
        @Parameter(description = "Page number (0-based)") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "20") int size,
        @Parameter(description = "Sort by field") @RequestParam(defaultValue = "createdAt") String sortBy,
        @Parameter(description = "Sort direction") @RequestParam(defaultValue = "desc") String sortDir) {
        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        PagedResponse<LeaveRequestResponse> response = leaveRequestService.getMyLeaves(pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Get team leaves", description = "Retrieves leave requests of employees reporting to the authenticated user")
    @GetMapping("/team")
    public ResponseEntity<ApiResponse<PagedResponse<LeaveRequestResponse>>> getTeamLeaves(
        @Parameter(description = "Page number (0-based)") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "20") int size,
        @Parameter(description = "Sort by field") @RequestParam(defaultValue = "createdAt") String sortBy,
        @Parameter(description = "Sort direction") @RequestParam(defaultValue = "desc") String sortDir) {
        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        PagedResponse<LeaveRequestResponse> response = leaveRequestService.getTeamLeaves(pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Get pending approvals", description = "Retrieves leave requests pending the authenticated user's approval")
    @GetMapping("/pending")
    public ResponseEntity<ApiResponse<PagedResponse<LeaveRequestResponse>>> getPendingApprovals(
        @Parameter(description = "Page number (0-based)") @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "20") int size,
        @Parameter(description = "Sort by field") @RequestParam(defaultValue = "createdAt") String sortBy,
        @Parameter(description = "Sort direction") @RequestParam(defaultValue = "desc") String sortDir) {
        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        PagedResponse<LeaveRequestResponse> response = leaveRequestService.getPendingApprovals(pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Approve a leave request", description = "Approves a pending leave request")
    @PutMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<LeaveRequestResponse>> approveLeave(
        @PathVariable Long id,
        @RequestBody LeaveActionRequest request) {
        LeaveRequestResponse response = leaveRequestService.approveLeave(id, request);
        return ResponseEntity.ok(ApiResponse.success("Leave request approved", response));
    }

    @Operation(summary = "Reject a leave request", description = "Rejects a pending leave request")
    @PutMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<LeaveRequestResponse>> rejectLeave(
        @PathVariable Long id,
        @Valid @RequestBody LeaveActionRequest request) {
        LeaveRequestResponse response = leaveRequestService.rejectLeave(id, request);
        return ResponseEntity.ok(ApiResponse.success("Leave request rejected", response));
    }

    @Operation(summary = "Cancel a leave request", description = "Cancels the authenticated user's pending leave request")
    @PutMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<LeaveRequestResponse>> cancelLeave(
        @PathVariable Long id,
        @RequestParam(required = false) String reason) {
        LeaveRequestResponse response = leaveRequestService.cancelLeave(id, reason);
        return ResponseEntity.ok(ApiResponse.success("Leave request cancelled", response));
    }

    @Operation(summary = "Get leave balance", description = "Retrieves leave balance for the authenticated user")
    @GetMapping("/balance")
    public ResponseEntity<ApiResponse<List<LeaveBalanceResponse>>> getLeaveBalance(
        @Parameter(description = "Leave year") @RequestParam(required = false) Integer year) {
        List<LeaveBalanceResponse> response = leaveRequestService.getLeaveBalance(year);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Get leave calendar", description = "Retrieves the leave calendar for a month with approved leaves and holidays")
    @GetMapping("/calendar")
    public ResponseEntity<ApiResponse<List<LeaveCalendarDay>>> getLeaveCalendar(
        @Parameter(description = "Month (1-12)") @RequestParam(required = false) Integer month,
        @Parameter(description = "Year") @RequestParam(required = false) Integer year) {
        int calYear = year != null ? year : java.time.LocalDate.now().getYear();
        int calMonth = month != null ? month : java.time.LocalDate.now().getMonthValue();
        List<LeaveCalendarDay> response = leaveRequestService.getLeaveCalendar(calMonth, calYear);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    private Pageable buildPageable(int page, int size, String sortBy, String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        return PageRequest.of(page, size, sort);
    }
}
