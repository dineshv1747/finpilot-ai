package com.finpilot.ai.tools;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Tool arguments come from the AI, not a validated @RequestBody, so DTOs built
 * from them need explicit validation - reuses the same bean-validation
 * annotations the REST controllers rely on, rather than duplicating checks.
 */
final class ToolValidation {

    private ToolValidation() {
    }

    static <T> void validate(Validator validator, T value) {
        Set<ConstraintViolation<T>> violations = validator.validate(value);
        if (!violations.isEmpty()) {
            String message = violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .collect(Collectors.joining("; "));
            throw new IllegalArgumentException(message);
        }
    }
}
