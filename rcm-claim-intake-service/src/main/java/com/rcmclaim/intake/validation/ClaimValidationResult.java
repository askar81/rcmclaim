package com.rcmclaim.intake.validation;

import com.rcmclaim.common.error.ValidationError;

import java.util.List;

public record ClaimValidationResult(List<ValidationError> errors) {

    public boolean isValid() {
        return errors.isEmpty();
    }

    public static ClaimValidationResult valid() {
        return new ClaimValidationResult(List.of());
    }
}
