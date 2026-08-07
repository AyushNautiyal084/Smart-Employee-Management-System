package com.thdc.sems.domain.common.exception;

/**
 * Exception thrown when an entity is not found in the system.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
public class EntityNotFoundException extends DomainException {

    private static final String ERROR_CODE = "ENTITY_NOT_FOUND";

    public EntityNotFoundException(String entityName, Object identifier) {
        super(String.format("%s not found with identifier: %s", entityName, identifier), ERROR_CODE);
    }

    public EntityNotFoundException(String message) {
        super(message, ERROR_CODE);
    }
}
