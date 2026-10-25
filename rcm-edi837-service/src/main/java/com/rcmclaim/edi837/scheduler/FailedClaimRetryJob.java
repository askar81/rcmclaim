package com.rcmclaim.edi837.scheduler;

import com.rcmclaim.common.claim.ClaimStatus;
import com.rcmclaim.edi837.config.Edi837Properties;
import com.rcmclaim.edi837.domain.EdiClaimEntity;
import com.rcmclaim.edi837.repository.EdiClaimRepository;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Hourly: moves GENERATION_FAILED claims back to READY_FOR_837, at most edi837.max-retry-attempts times. */
@Component
public class FailedClaimRetryJob {

    private static final Logger log = LoggerFactory.getLogger(FailedClaimRetryJob.class);

    private final EdiClaimRepository claimRepository;
    private final Edi837Properties properties;

    public FailedClaimRetryJob(EdiClaimRepository claimRepository, Edi837Properties properties) {
        this.claimRepository = claimRepository;
        this.properties = properties;
    }

    @Scheduled(cron = "${edi837.retry.cron:0 0 * * * *}")
    @SchedulerLock(name = "edi837-failed-claim-retry", lockAtMostFor = "5m", lockAtLeastFor = "10s")
    @Transactional
    public void run() {
        List<EdiClaimEntity> failed = claimRepository.findByStatus(ClaimStatus.GENERATION_FAILED);
        int retried = 0;
        for (EdiClaimEntity claim : failed) {
            if (claim.getRetryCount() < properties.getMaxRetryAttempts()) {
                claim.markReadyForRetry();
                claimRepository.save(claim);
                retried++;
            }
        }
        if (retried > 0) {
            log.info("Requeued {} of {} GENERATION_FAILED claims for retry", retried, failed.size());
        }
    }
}
