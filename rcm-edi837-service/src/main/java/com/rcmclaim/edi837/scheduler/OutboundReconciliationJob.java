package com.rcmclaim.edi837.scheduler;

import com.rcmclaim.common.claim.ClaimStatus;
import com.rcmclaim.edi837.config.ClearinghouseSettings;
import com.rcmclaim.edi837.config.Edi837Properties;
import com.rcmclaim.edi837.domain.EdiClaimEntity;
import com.rcmclaim.edi837.repository.EdiClaimRepository;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Hourly: finds {@code .tmp} files left behind by a write that never completed its
 * rename, and DB rows marked FILE_GENERATED whose file no longer exists on disk.
 * Both are only reported (logged); nothing is deleted automatically.
 */
@Component
public class OutboundReconciliationJob {

    private static final Logger log = LoggerFactory.getLogger(OutboundReconciliationJob.class);
    private static final long ORPHAN_TMP_GRACE_MINUTES = 5;

    private final EdiClaimRepository claimRepository;
    private final Edi837Properties properties;

    public OutboundReconciliationJob(EdiClaimRepository claimRepository, Edi837Properties properties) {
        this.claimRepository = claimRepository;
        this.properties = properties;
    }

    @Scheduled(cron = "${edi837.reconciliation.cron:0 30 * * * *}")
    @SchedulerLock(name = "edi837-outbound-reconciliation", lockAtMostFor = "5m", lockAtLeastFor = "10s")
    public void run() {
        for (var entry : properties.getClearinghouses().entrySet()) {
            reportOrphanTmpFiles(entry.getKey(), entry.getValue());
        }
        reportMissingFiles();
    }

    private void reportOrphanTmpFiles(String clearinghouse, ClearinghouseSettings settings) {
        Path dir = Path.of(settings.getOutputPath());
        if (!Files.isDirectory(dir)) {
            return;
        }
        Instant cutoff = Instant.now().minusSeconds(ORPHAN_TMP_GRACE_MINUTES * 60);
        try (Stream<Path> files = Files.list(dir)) {
            files.filter(p -> p.getFileName().toString().endsWith(".tmp"))
                    .filter(p -> isOlderThan(p, cutoff))
                    .forEach(p -> log.warn("Orphan .tmp file for clearinghouse {}: {}", clearinghouse, p));
        } catch (IOException e) {
            log.error("Failed to scan {} for orphan files", dir, e);
        }
    }

    private boolean isOlderThan(Path path, Instant cutoff) {
        try {
            return Files.getLastModifiedTime(path).toInstant().isBefore(cutoff);
        } catch (IOException e) {
            return false;
        }
    }

    private void reportMissingFiles() {
        Set<String> checkedPaths = new HashSet<>();
        for (EdiClaimEntity claim : claimRepository.findByStatus(ClaimStatus.FILE_GENERATED)) {
            if (claim.getFileName() == null || !checkedPaths.add(claim.getClearinghouse() + "/" + claim.getFileName())) {
                continue;
            }
            ClearinghouseSettings settings = properties.getClearinghouses().get(claim.getClearinghouse());
            if (settings == null) {
                continue;
            }
            Path expected = Path.of(settings.getOutputPath()).resolve(claim.getFileName());
            if (!Files.exists(expected)) {
                log.warn("Claim {} v{} is FILE_GENERATED but {} does not exist on disk",
                        claim.getClaimId(), claim.getClaimVersion(), expected);
            }
        }
    }
}
