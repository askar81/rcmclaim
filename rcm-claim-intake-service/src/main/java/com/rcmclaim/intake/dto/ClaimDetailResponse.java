package com.rcmclaim.intake.dto;

import com.rcmclaim.common.claim.ClaimStatus;
import com.rcmclaim.common.claim.ClaimType;

import java.math.BigDecimal;
import java.time.Instant;

public record ClaimDetailResponse(
        String claimId,
        Integer claimVersion,
        ClaimType claimType,
        ClaimStatus status,
        String clearinghouse,
        String patientControlNumber,
        BigDecimal totalCharge,
        String rejectionReasons,
        String rawClaimJson,
        Instant receivedAt,
        Instant updatedAt
) {
}
