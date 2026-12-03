package com.rcmclaim.edi837.response.scheduler;

import com.rcmclaim.edi837.config.Edi837Properties;
import com.rcmclaim.edi837.response.service.ResponseFileStagingService;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Hourly: re-attempts staging for FAILED response files, up to edi837.max-retry-attempts times. */
@Component
public class ResponseFileRetryJob {

    private static final Logger log = LoggerFactory.getLogger(ResponseFileRetryJob.class);

    private final Edi837Properties properties;
    private final ResponseFileStagingService stagingService;

    public ResponseFileRetryJob(Edi837Properties properties, ResponseFileStagingService stagingService) {
        this.properties = properties;
        this.stagingService = stagingService;
    }

    @Scheduled(cron = "${edi837.response-files.retry-cron:0 0 * * * *}")
    @SchedulerLock(name = "edi837-response-file-retry", lockAtMostFor = "5m", lockAtLeastFor = "10s")
    public void run() {
        int staged = stagingService.retryFailed(properties.getMaxRetryAttempts());
        if (staged > 0) {
            log.info("Retried and staged {} previously-failed response file(s)", staged);
        }
    }
}
