package com.thdc.sems.domain.leave.model;

import com.thdc.sems.domain.common.model.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;

import java.time.LocalDate;

/**
 * Leave balance entity for tracking employee leave entitlements.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "leave_balances", indexes = {
    @Index(name = "idx_leave_balance_employee", columnList = "employee_id"),
    @Index(name = "idx_leave_balance_employee_type", columnList = "employee_id, leave_type_id", unique = true),
    @Index(name = "idx_leave_balance_year", columnList = "year")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)
public class LeaveBalance extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "leave_type_id", nullable = false)
    private Long leaveTypeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "leave_type", nullable = false, length = 30)
    private LeaveRequest.LeaveType leaveType;

    @Column(nullable = false)
    private Integer year;

    @Column(name = "opening_balance", nullable = false)
    @Builder.Default
    private Integer openingBalance = 0;

    @Column(name = "credited", nullable = false)
    @Builder.Default
    private Integer credited = 0;

    @Column(name = "used", nullable = false)
    @Builder.Default
    private Integer used = 0;

    @Column(name = "pending", nullable = false)
    @Builder.Default
    private Integer pending = 0;

    @Column(name = "available", nullable = false)
    @Builder.Default
    private Integer available = 0;

    @Column(name = "carried_forward")
    @Builder.Default
    private Integer carriedForward = 0;

    @Column(name = "encashed")
    @Builder.Default
    private Integer encashed = 0;

    @Column(name = "lapsed")
    @Builder.Default
    private Integer lapsed = 0;

    @Column(name = "last_updated")
    private LocalDate lastUpdated;

    /**
     * Calculates available leave balance.
     *
     * @return available balance
     */
    public Integer calculateAvailable() {
        this.available = openingBalance + credited + carriedForward - used - pending - encashed;
        return this.available;
    }

    /**
     * Checks if sufficient balance is available.
     *
     * @param days requested days
     * @return true if balance is sufficient
     */
    public boolean hasSufficientBalance(int days) {
        return calculateAvailable() >= days;
    }
}
