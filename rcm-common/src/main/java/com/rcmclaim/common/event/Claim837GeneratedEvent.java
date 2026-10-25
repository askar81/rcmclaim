package com.rcmclaim.common.event;

import java.time.Instant;

/**
 * Published to {@code rcm.claims.837.generated} once a claim's 837 file has been written
 * and the claim marked {@code FILE_GENERATED}.
 */
public record Claim837GeneratedEvent(
        String claimId,
        int claimVersion,
        String fileName,
        String clearinghouse,
        String isa13,
        String gs06,
        String st02,
        Instant occurredAt
) {
}
