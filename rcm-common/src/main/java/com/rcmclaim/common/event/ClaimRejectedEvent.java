package com.rcmclaim.common.event;

import java.time.Instant;
import java.util.List;

/**
 * Published when a claim fails validation in claim-intake-service and is saved as {@code REJECTED}.
 */
public record ClaimRejectedEvent(
        String claimId,
        int claimVersion,
        List<String> reasons,
        Instant occurredAt
) {
}
