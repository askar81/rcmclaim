package com.rcmclaim.common.event;

import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.common.claim.ClaimType;

import java.time.Instant;

/**
 * Published to {@code rcm.claims.ready} once a claim has been validated and persisted
 * with status {@code READY_FOR_837}. Carries the full claim payload so downstream
 * consumers (edi837-service) can build on it without a synchronous call back to
 * claim-intake-service.
 */
public record ClaimReadyEvent(
        String claimId,
        int claimVersion,
        ClaimType claimType,
        String clearinghouse,
        Instant occurredAt,
        ClaimMessage claim
) {
}
