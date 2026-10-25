package com.rcmclaim.intake.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.common.claim.ClaimStatus;
import com.rcmclaim.common.error.ValidationError;
import com.rcmclaim.common.event.ClaimReadyEvent;
import com.rcmclaim.intake.domain.ClaimEntity;
import com.rcmclaim.intake.kafka.ClaimEventPublisher;
import com.rcmclaim.intake.kafka.ClaimRejectedException;
import com.rcmclaim.intake.repository.ClaimRepository;
import com.rcmclaim.intake.validation.ClaimValidationResult;
import com.rcmclaim.intake.validation.ClaimValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ClaimIntakeService {

    private static final Logger log = LoggerFactory.getLogger(ClaimIntakeService.class);

    private final ClaimRepository claimRepository;
    private final ClaimValidator claimValidator;
    private final ClaimEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    public ClaimIntakeService(ClaimRepository claimRepository, ClaimValidator claimValidator,
                               ClaimEventPublisher eventPublisher, ObjectMapper objectMapper) {
        this.claimRepository = claimRepository;
        this.claimValidator = claimValidator;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void processInboundClaim(ClaimMessage claim) {
        if (claimRepository.existsByClaimIdAndClaimVersion(claim.claimId(), claim.claimVersion())) {
            log.info("Skipping duplicate claim {} version {}", claim.claimId(), claim.claimVersion());
            return;
        }

        String rawJson = toJson(claim);
        ClaimValidationResult result = claimValidator.validate(claim);

        if (!result.isValid()) {
            persist(claim, rawJson, ClaimStatus.REJECTED, result.errors());
            throw new ClaimRejectedException(claim.claimId(), result.errors());
        }

        try {
            persist(claim, rawJson, ClaimStatus.READY_FOR_837, List.of());
        } catch (DataIntegrityViolationException e) {
            log.info("Concurrent duplicate detected for claim {} version {}", claim.claimId(), claim.claimVersion());
            return;
        }

        eventPublisher.publishReady(new ClaimReadyEvent(
                claim.claimId(), claim.claimVersion(), claim.claimType(), claim.clearinghouse(), Instant.now(), claim));
    }

    private void persist(ClaimMessage claim, String rawJson, ClaimStatus status, List<ValidationError> errors) {
        String reasons = errors.isEmpty() ? null : errors.stream().map(Object::toString).collect(Collectors.joining("; "));
        ClaimEntity entity = new ClaimEntity(
                claim.claimId(), claim.claimVersion(), claim.claimType(), status,
                claim.clearinghouse(), claim.patientControlNumber(), claim.totalCharge(), rawJson, reasons);
        claimRepository.save(entity);
    }

    private String toJson(ClaimMessage claim) {
        try {
            return objectMapper.writeValueAsString(claim);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize claim " + claim.claimId(), e);
        }
    }
}
