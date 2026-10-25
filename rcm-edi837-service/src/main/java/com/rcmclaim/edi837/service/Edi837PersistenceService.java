package com.rcmclaim.edi837.service;

import com.rcmclaim.common.event.Claim837GeneratedEvent;
import com.rcmclaim.edi837.domain.EdiClaimEntity;
import com.rcmclaim.edi837.domain.FileAuditEntity;
import com.rcmclaim.edi837.kafka.Claim837GeneratedEventPublisher;
import com.rcmclaim.edi837.repository.EdiClaimRepository;
import com.rcmclaim.edi837.repository.FileAuditRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Separate bean so {@link Edi837FileWriterService} calls these through the Spring AOP
 * proxy (self-invoking {@code @Transactional} methods on the same instance would
 * silently run without a transaction).
 */
@Component
class Edi837PersistenceService {

    private final EdiClaimRepository claimRepository;
    private final FileAuditRepository fileAuditRepository;
    private final Claim837GeneratedEventPublisher eventPublisher;

    Edi837PersistenceService(EdiClaimRepository claimRepository, FileAuditRepository fileAuditRepository,
                              Claim837GeneratedEventPublisher eventPublisher) {
        this.claimRepository = claimRepository;
        this.fileAuditRepository = fileAuditRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    void markGroupGenerated(ClaimGroup group, String fileName, String isa13, String gs06, String firstSt02,
                             BigDecimal totalCharge) {
        for (EdiClaimEntity claim : group.claims()) {
            claim.markFileGenerated(fileName, isa13, gs06, firstSt02);
            claimRepository.save(claim);
        }
        fileAuditRepository.save(new FileAuditEntity(
                fileName, group.clearinghouse(), isa13, gs06, group.claims().size(), totalCharge, "GENERATED"));

        for (EdiClaimEntity claim : group.claims()) {
            eventPublisher.publish(new Claim837GeneratedEvent(
                    claim.getClaimId(), claim.getClaimVersion(), fileName, group.clearinghouse(),
                    isa13, gs06, firstSt02, Instant.now()));
        }
    }

    @Transactional
    void markGroupFailed(ClaimGroup group, String errorMessage) {
        for (EdiClaimEntity claim : group.claims()) {
            claim.markGenerationFailed(errorMessage);
            claimRepository.save(claim);
        }
    }
}
