package com.rcmclaim.edi837.repository;

import com.rcmclaim.common.claim.ClaimStatus;
import com.rcmclaim.edi837.domain.EdiClaimEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EdiClaimRepository extends JpaRepository<EdiClaimEntity, Long> {

    boolean existsByClaimIdAndClaimVersion(String claimId, Integer claimVersion);

    List<EdiClaimEntity> findByStatus(ClaimStatus status);

    List<EdiClaimEntity> findByStatusAndClearinghouseAndClaimType(
            ClaimStatus status, String clearinghouse, com.rcmclaim.common.claim.ClaimType claimType);
}
