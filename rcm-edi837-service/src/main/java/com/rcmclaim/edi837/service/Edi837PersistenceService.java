package com.rcmclaim.edi837.service;

import com.rcmclaim.edi837.domain.EdiClaimEntity;
import com.rcmclaim.edi837.domain.FileAuditEntity;
import com.rcmclaim.edi837.repository.EdiClaimRepository;
import com.rcmclaim.edi837.repository.FileAuditRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * Separate bean so {@link Edi837FileWriterService} calls these through the Spring AOP
 * proxy (self-invoking {@code @Transactional} methods on the same instance would
 * silently run without a transaction). Deliberately does not publish the
 * {@code Claim837GeneratedEvent} itself -- the caller does that only after this method
 * returns (i.e. after the transaction commits), so a Kafka outage can't roll back claims
 * that were already correctly marked FILE_GENERATED against a file already on disk.
 */
@Component
class Edi837PersistenceService {

    private final EdiClaimRepository claimRepository;
    private final FileAuditRepository fileAuditRepository;

    Edi837PersistenceService(EdiClaimRepository claimRepository, FileAuditRepository fileAuditRepository) {
        this.claimRepository = claimRepository;
        this.fileAuditRepository = fileAuditRepository;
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
    }

    @Transactional
    void markGroupFailed(ClaimGroup group, String errorMessage) {
        for (EdiClaimEntity claim : group.claims()) {
            claim.markGenerationFailed(errorMessage);
            claimRepository.save(claim);
        }
    }
}
