package com.thdc.sems.application.dto.response;

import com.thdc.sems.domain.leave.model.LeaveRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Response DTO for leave request details.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Leave request details")
public class LeaveRequestResponse {

    @Schema(description = "Leave request ID", example = "1")
    private Long id;

    @Schema(description = "Employee ID", example = "3")
    private Long employeeId;

    @Schema(description = "Employee code", example = "EMP003")
    private String employeeCode;

    @Schema(description = "Employee full name", example = "John Doe")
    private String employeeName;

    @Schema(description = "Department name", example = "Engineering")
    private String departmentName;

    @Schema(description = "Leave type", example = "CL")
    private LeaveRequest.LeaveType leaveType;

    @Schema(description = "Leave start date", example = "2026-08-10")
    private LocalDate startDate;

    @Schema(description = "Leave end date", example = "2026-08-12")
    private LocalDate endDate;

    @Schema(description = "Total leave days", example = "3")
    private Integer totalDays;

    @Schema(description = "Reason for leave", example = "Family function")
    private String reason;

    @Schema(description = "Leave status", example = "PENDING")
    private LeaveRequest.LeaveStatus status;

    @Schema(description = "Approver employee ID", example = "2")
    private Long approverId;

    @Schema(description = "Approver name", example = "HR Manager")
    private String approverName;

    @Schema(description = "Approval date", example = "2026-08-08")
    private LocalDate approvalDate;

    @Schema(description = "Approval remarks")
    private String approvalRemarks;

    @Schema(description = "Rejection reason")
    private String rejectionReason;

    @Schema(description = "Whether half-day leave", example = "false")
    private Boolean isHalfDay;

    @Schema(description = "Half-day type (FIRST_HALF/SECOND_HALF)")
    private String halfDayType;

    @Schema(description = "Contact number during leave")
    private String contactNumber;

    @Schema(description = "Address during leave")
    private String addressDuringLeave;

    @Schema(description = "Created timestamp")
    private String createdAt;
}
