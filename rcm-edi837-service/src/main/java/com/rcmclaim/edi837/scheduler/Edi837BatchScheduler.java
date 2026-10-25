package com.rcmclaim.edi837.scheduler;

import com.rcmclaim.common.claim.ClaimStatus;
import com.rcmclaim.edi837.config.Edi837Properties;
import com.rcmclaim.edi837.domain.EdiClaimEntity;
import com.rcmclaim.edi837.repository.EdiClaimRepository;
import com.rcmclaim.edi837.service.ClaimGroup;
import com.rcmclaim.edi837.service.ClaimGroupingService;
import com.rcmclaim.edi837.service.Edi837FileWriterService;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class Edi837BatchScheduler {

    private static final Logger log = LoggerFactory.getLogger(Edi837BatchScheduler.class);

    private final EdiClaimRepository claimRepository;
    private final ClaimGroupingService groupingService;
    private final Edi837FileWriterService fileWriterService;
    private final Edi837Properties properties;

    public Edi837BatchScheduler(EdiClaimRepository claimRepository, ClaimGroupingService groupingService,
                                 Edi837FileWriterService fileWriterService, Edi837Properties properties) {
        this.claimRepository = claimRepository;
        this.groupingService = groupingService;
        this.fileWriterService = fileWriterService;
        this.properties = properties;
    }

    @Scheduled(cron = "${edi837.scheduler.cron:0 */15 * * * *}")
    @SchedulerLock(name = "edi837-batch", lockAtMostFor = "10m", lockAtLeastFor = "10s")
    public void run() {
        if (!properties.isSchedulerEnabled()) {
            log.debug("edi837.scheduler.enabled=false, skipping run");
            return;
        }
        runBatch();
    }

    public int runBatch() {
        List<EdiClaimEntity> readyClaims = claimRepository.findByStatus(ClaimStatus.READY_FOR_837).stream()
                .limit(properties.getBatchMaxClaims())
                .toList();

        if (readyClaims.isEmpty()) {
            log.debug("No READY_FOR_837 claims to process");
            return 0;
        }

        List<ClaimGroup> groups = groupingService.group(readyClaims);
        log.info("Processing {} claims in {} group(s)", readyClaims.size(), groups.size());

        for (ClaimGroup group : groups) {
            fileWriterService.writeGroup(group);
        }
        return readyClaims.size();
    }
}
