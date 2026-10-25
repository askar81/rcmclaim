package com.rcmclaim.intake.kafka;

import com.rcmclaim.common.error.ValidationError;

import java.util.List;

/**
 * Thrown after a claim has already been persisted with status {@code REJECTED}, purely to
 * signal the Kafka error handler to route the original record to the DLQ. Never retried.
 */
public class ClaimRejectedException extends RuntimeException {

    private final List<ValidationError> errors;

    public ClaimRejectedException(String claimId, List<ValidationError> errors) {
        super("Claim " + claimId + " failed validation: " + errors);
        this.errors = errors;
    }

    public List<ValidationError> errors() {
        return errors;
    }
}
