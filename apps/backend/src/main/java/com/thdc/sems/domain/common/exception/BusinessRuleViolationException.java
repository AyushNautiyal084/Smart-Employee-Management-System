package com.thdc.sems.domain.common.exception;

/**
 * Exception thrown when a business rule is violated.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public class BusinessRuleViolationException extends DomainException {

    private static final String ERROR_CODE = "BUSINESS_RULE_VIOLATION";

    public BusinessRuleViolationException(String message) {
        super(message, ERROR_CODE);
    }

    public BusinessRuleViolationException(String message, String errorCode) {
        super(message, errorCode);
    }
}
