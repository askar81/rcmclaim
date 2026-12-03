package com.rcmclaim.edi837.response.scheduler;

import com.rcmclaim.edi837.config.Edi837Properties;
import com.rcmclaim.edi837.response.service.ResponseFileIngestionService;
import com.rcmclaim.edi837.response.service.ResponseFileStagingService;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Picks up new clearinghouse response files (999/277CA/835) from each configured
 * clearinghouse's inbound folder and stages them. Runs frequently since response files
 * are typically smaller and more time-sensitive than the outbound 837 batch.
 */
@Component
public class InboundResponseFileJob {

    private static final Logger log = LoggerFactory.getLogger(InboundResponseFileJob.class);

    private final Edi837Properties properties;
    private final ResponseFileIngestionService ingestionService;
    private final ResponseFileStagingService stagingService;

    public InboundResponseFileJob(Edi837Properties properties, ResponseFileIngestionService ingestionService,
                                   ResponseFileStagingService stagingService) {
        this.properties = properties;
        this.ingestionService = ingestionService;
        this.stagingService = stagingService;
    }

    @Scheduled(cron = "${edi837.response-files.inbound-cron:0 */5 * * * *}")
    @SchedulerLock(name = "edi837-inbound-response-files", lockAtMostFor = "5m", lockAtLeastFor = "10s")
    public void run() {
        runOnce();
    }

    public int runOnce() {
        int totalIngested = 0;
        for (String clearinghouse : properties.getClearinghouses().keySet()) {
            totalIngested += ingestionService.ingestNewFiles(clearinghouse);
        }
        int staged = stagingService.stagePending();
        if (totalIngested > 0 || staged > 0) {
            log.info("Ingested {} new response file(s), staged {}", totalIngested, staged);
        }
        return staged;
    }
}
