package com.thdc.sems.domain.leave.model;

import com.thdc.sems.domain.common.model.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

import java.time.LocalDate;

/**
 * Leave request entity for managing employee leave applications.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "leave_requests", indexes = {
    @Index(name = "idx_leave_employee_id", columnList = "employee_id"),
    @Index(name = "idx_leave_status", columnList = "status"),
    @Index(name = "idx_leave_start_date", columnList = "start_date"),
    @Index(name = "idx_leave_employee_dates", columnList = "employee_id, start_date, end_date")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
public class LeaveRequest extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "leave_type_id", nullable = false)
    private Long leaveTypeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "leave_type", nullable = false, length = 30)
    private LeaveType leaveType;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "total_days", nullable = false)
    private Integer totalDays;

    @Column(length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private LeaveStatus status = LeaveStatus.PENDING;

    @Column(name = "approver_id")
    private Long approverId;

    @Column(name = "approval_date")
    private LocalDate approvalDate;

    @Column(name = "approval_remarks", length = 500)
    private String approvalRemarks;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Column(name = "cancelled_at")
    private LocalDate cancelledAt;

    @Column(name = "cancelled_by")
    private Long cancelledBy;

    @Column(name = "cancellation_reason", length = 500)
    private String cancellationReason;

    @Column(name = "contact_number", length = 20)
    private String contactNumber;

    @Column(name = "address_during_leave", length = 500)
    private String addressDuringLeave;

    @Column(name = "is_half_day")
    @Builder.Default
    private Boolean isHalfDay = false;

    @Column(name = "half_day_type", length = 10)
    private String halfDayType;

    @Column(name = "attachment_url", length = 500)
    private String attachmentUrl;

    /**
     * Calculates total leave days.
     *
     * @return number of days
     */
    public Integer calculateTotalDays() {
        if (startDate != null && endDate != null) {
            long days = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1;
            this.totalDays = (int) days;
            return this.totalDays;
        }
        return 0;
    }

    /**
     * Leave type enumeration.
     */
    public enum LeaveType {
        CL, PL, SL, EL, ML, PL, LWP, RH, OPTIONAL
    }

    /**
     * Leave status enumeration.
     */
    public enum LeaveStatus {
        PENDING, APPROVED, REJECTED, CANCELLED, WITHDRAWN
    }
}
