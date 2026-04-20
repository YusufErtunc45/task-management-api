package com.taskmanagement.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * On create: disallows instantiating a task already in DONE (workflow should reach DONE later).
 * Full transition rules remain in {@link com.taskmanagement.service.TaskService}.
 */
@Documented
@Constraint(validatedBy = ValidTaskStatusValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidTaskStatus {

    String message() default "Invalid task status for this operation";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
