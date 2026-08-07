package com.thdc.sems.domain.common.exception;

/**
 * Base exception for all domain-specific exceptions in SEMS.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public abstract class DomainException extends RuntimeException {

    private final String errorCode;

    protected DomainException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    protected DomainException(String message, String errorCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
