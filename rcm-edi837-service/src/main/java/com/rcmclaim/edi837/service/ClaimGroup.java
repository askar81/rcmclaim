package com.rcmclaim.edi837.service;

import com.rcmclaim.common.claim.ClaimType;
import com.rcmclaim.edi837.domain.EdiClaimEntity;

import java.util.List;

/** Claims that share a claim type and clearinghouse, destined for one X12 interchange. */
public record ClaimGroup(ClaimType claimType, String clearinghouse, List<EdiClaimEntity> claims) {
}
