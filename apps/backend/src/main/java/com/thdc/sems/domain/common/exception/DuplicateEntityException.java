package com.thdc.sems.domain.common.exception;

/**
 * Exception thrown when an entity with a unique field already exists.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public class DuplicateEntityException extends DomainException {

    private static final String ERROR_CODE = "DUPLICATE_ENTITY";

    public DuplicateEntityException(String entityName, String field, Object value) {
        super(String.format("%s already exists with %s: %s", entityName, field, value), ERROR_CODE);
    }

    public DuplicateEntityException(String message) {
        super(message, ERROR_CODE);
    }
}
