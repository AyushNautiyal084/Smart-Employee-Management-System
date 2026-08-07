package com.thdc.sems.infrastructure.audit;

import com.thdc.sems.domain.report.model.AuditLog;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation for marking methods that should be audited.
 *
 * @author SEMS Team
 * @version 1.0.0
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Auditable {

    /**
     * The action being performed.
     */
    AuditLog.AuditAction action();

    /**
     * The type of entity being operated on.
     */
    String entityType() default "";

    /**
     * The module where the operation occurs.
     */
    String module() default "";

    /**
     * The sub-module for more granular categorization.
     */
    String subModule() default "";

    /**
     * Description of the operation.
     */
    String description() default "";

    /**
     * Whether to log method parameters.
     */
    boolean logParameters() default false;

    /**
     * Whether to log the return value.
     */
    boolean logResult() default false;
}
