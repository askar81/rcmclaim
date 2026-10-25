package com.rcmclaim.edi837.service;

import com.rcmclaim.edi837.domain.EdiClaimEntity;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Groups READY_FOR_837 claims by claim type (837P vs 837I) and clearinghouse/receiver,
 * so each group becomes one X12 interchange. Usage indicator (P/T) is resolved per
 * clearinghouse from configuration rather than per claim, since the claim contract has
 * no test/production flag of its own.
 */
@Component
public class ClaimGroupingService {

    public List<ClaimGroup> group(List<EdiClaimEntity> claims) {
        Map<String, List<EdiClaimEntity>> byKey = new LinkedHashMap<>();
        for (EdiClaimEntity claim : claims) {
            String key = claim.getClaimType() + "|" + claim.getClearinghouse();
            byKey.computeIfAbsent(key, k -> new ArrayList<>()).add(claim);
        }
        List<ClaimGroup> groups = new ArrayList<>();
        for (List<EdiClaimEntity> groupClaims : byKey.values()) {
            EdiClaimEntity first = groupClaims.get(0);
            groups.add(new ClaimGroup(first.getClaimType(), first.getClearinghouse(), groupClaims));
        }
        return groups;
    }
}
