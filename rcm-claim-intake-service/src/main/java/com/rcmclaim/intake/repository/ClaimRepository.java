package com.rcmclaim.intake.repository;

import com.rcmclaim.common.claim.ClaimStatus;
import com.rcmclaim.intake.domain.ClaimEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClaimRepository extends JpaRepository<ClaimEntity, Long> {

    Optional<ClaimEntity> findTopByClaimIdOrderByClaimVersionDesc(String claimId);

    List<ClaimEntity> findByStatus(ClaimStatus status);

    boolean existsByClaimIdAndClaimVersion(String claimId, Integer claimVersion);
}
