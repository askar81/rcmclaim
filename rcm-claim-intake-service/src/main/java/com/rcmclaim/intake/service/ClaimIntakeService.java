package com.rcmclaim.intake.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.common.claim.ClaimStatus;
import com.rcmclaim.common.event.ClaimReadyEvent;
import com.rcmclaim.intake.kafka.ClaimEventPublisher;
import com.rcmclaim.intake.kafka.ClaimRejectedException;
import com.rcmclaim.intake.validation.ClaimValidationResult;
import com.rcmclaim.intake.validation.ClaimValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;

/**
 * Orchestrates validation, persistence and event publishing for one inbound claim.
 * Deliberately not {@code @Transactional} itself: the DB write (in
 * {@link ClaimPersistenceService#trySave}) must commit on its own before this method
 * either throws {@link ClaimRejectedException} (to route the record to the DLQ) or
 * attempts the Kafka publish -- otherwise a DLQ throw or a Kafka outage would roll back
 * the claim that was just durably saved.
 */
@Service
public class ClaimIntakeService {

    private static final Logger log = LoggerFactory.getLogger(ClaimIntakeService.class);

    private final ClaimValidator claimValidator;
    private final ClaimPersistenceService persistenceService;
    private final ClaimEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    public ClaimIntakeService(ClaimValidator claimValidator, ClaimPersistenceService persistenceService,
                               ClaimEventPublisher eventPublisher, ObjectMapper objectMapper) {
        this.claimValidator = claimValidator;
        this.persistenceService = persistenceService;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
    }

    public void processInboundClaim(ClaimMessage claim) {
        String rawJson = toJson(claim);
        ClaimValidationResult result = claimValidator.validate(claim);
        ClaimStatus status = result.isValid() ? ClaimStatus.READY_FOR_837 : ClaimStatus.REJECTED;

        boolean saved = persistenceService.trySave(claim, rawJson, status, result.errors());
        if (!saved) {
            log.info("Skipping duplicate claim {} version {}", claim.claimId(), claim.claimVersion());
            return;
        }

        if (!result.isValid()) {
            throw new ClaimRejectedException(claim.claimId(), result.errors());
        }

        try {
            eventPublisher.publishReady(new ClaimReadyEvent(
                    claim.claimId(), claim.claimVersion(), claim.claimType(), claim.clearinghouse(), Instant.now(), claim));
        } catch (Exception e) {
            // The claim is already durably saved as READY_FOR_837; a publish failure is a delivery
            // concern, not a reason to reject the claim or have the Kafka listener retry/DLQ it
            // (a retry would just find the claim already saved and skip, never retrying the publish).
            log.error("Claim {} v{} saved as READY_FOR_837 but failed to publish ClaimReadyEvent: {}",
                    claim.claimId(), claim.claimVersion(), e.getMessage(), e);
        }
    }

    private String toJson(ClaimMessage claim) {
        try {
            return objectMapper.writeValueAsString(claim);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize claim " + claim.claimId(), e);
        }
    }
}
