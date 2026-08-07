package com.thdc.sems.domain.common.exception;

/**
 * Exception thrown when employee has insufficient leave balance.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public class InsufficientLeaveBalanceException extends DomainException {

    private static final String ERROR_CODE = "INSUFFICIENT_LEAVE_BALANCE";

    public InsufficientLeaveBalanceException(String leaveType, int requested, int available) {
        super(String.format("Insufficient %s balance. Requested: %d, Available: %d", leaveType, requested, available), ERROR_CODE);
    }
}
