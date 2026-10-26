package com.rcmclaim.intake.service;

import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.common.claim.ClaimStatus;
import com.rcmclaim.common.error.ValidationError;
import com.rcmclaim.intake.domain.ClaimEntity;
import com.rcmclaim.intake.repository.ClaimRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Separate bean so {@link ClaimIntakeService} calls {@link #trySave} through the Spring
 * AOP proxy: the save must commit in its own transaction before the caller throws
 * {@code ClaimRejectedException} or attempts the Kafka publish, otherwise either of those
 * would roll back the save too (a self-invoked {@code @Transactional} method on the same
 * instance would silently run without a transaction, masking the same bug).
 */
@Component
class ClaimPersistenceService {

    private final ClaimRepository claimRepository;

    ClaimPersistenceService(ClaimRepository claimRepository) {
        this.claimRepository = claimRepository;
    }

    /** Returns false if the claim was already saved (idempotent skip); true once newly committed. */
    @Transactional
    boolean trySave(ClaimMessage claim, String rawJson, ClaimStatus status, List<ValidationError> errors) {
        if (claimRepository.existsByClaimIdAndClaimVersion(claim.claimId(), claim.claimVersion())) {
            return false;
        }
        String reasons = errors.isEmpty() ? null : errors.stream().map(Object::toString).collect(Collectors.joining("; "));
        ClaimEntity entity = new ClaimEntity(
                claim.claimId(), claim.claimVersion(), claim.claimType(), status,
                claim.clearinghouse(), claim.patientControlNumber(), claim.totalCharge(), rawJson, reasons);
        try {
            claimRepository.save(entity);
        } catch (DataIntegrityViolationException e) {
            return false;
        }
        return true;
    }
}
