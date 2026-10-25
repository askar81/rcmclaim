package com.rcmclaim.edi837.scheduler;

import com.rcmclaim.edi837.config.ClearinghouseSettings;
import com.rcmclaim.edi837.config.Edi837Properties;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.stream.Stream;

/** Daily at 02:00: moves files older than edi837.archive-retention-days to {@code <archivePath>/yyyy/MM}. */
@Component
public class OutboundArchiveJob {

    private static final Logger log = LoggerFactory.getLogger(OutboundArchiveJob.class);

    private final Edi837Properties properties;

    public OutboundArchiveJob(Edi837Properties properties) {
        this.properties = properties;
    }

    @Scheduled(cron = "${edi837.archive.cron:0 0 2 * * *}")
    @SchedulerLock(name = "edi837-outbound-archive", lockAtMostFor = "15m", lockAtLeastFor = "10s")
    public void run() {
        Instant cutoff = Instant.now().minusSeconds(properties.getArchiveRetentionDays() * 24L * 3600L);
        for (var entry : properties.getClearinghouses().entrySet()) {
            archiveOldFiles(entry.getValue(), cutoff);
        }
    }

    private void archiveOldFiles(ClearinghouseSettings settings, Instant cutoff) {
        if (settings.getArchivePath() == null) {
            return;
        }
        Path outputDir = Path.of(settings.getOutputPath());
        if (!Files.isDirectory(outputDir)) {
            return;
        }
        try (Stream<Path> files = Files.list(outputDir)) {
            files.filter(p -> p.getFileName().toString().endsWith(".x12"))
                    .filter(p -> isOlderThan(p, cutoff))
                    .forEach(p -> archiveOne(p, settings));
        } catch (IOException e) {
            log.error("Failed to scan {} for archival", outputDir, e);
        }
    }

    private boolean isOlderThan(Path path, Instant cutoff) {
        try {
            return Files.getLastModifiedTime(path).toInstant().isBefore(cutoff);
        } catch (IOException e) {
            return false;
        }
    }

    private void archiveOne(Path file, ClearinghouseSettings settings) {
        try {
            ZonedDateTime modified = Files.getLastModifiedTime(file).toInstant().atZone(ZoneId.systemDefault());
            Path targetDir = Path.of(settings.getArchivePath())
                    .resolve(modified.format(DateTimeFormatter.ofPattern("yyyy")))
                    .resolve(modified.format(DateTimeFormatter.ofPattern("MM")));
            Files.createDirectories(targetDir);
            Path target = targetDir.resolve(file.getFileName());
            Files.move(file, target, StandardCopyOption.REPLACE_EXISTING);
            log.info("Archived {} to {}", file, target);
        } catch (IOException e) {
            log.error("Failed to archive {}", file, e);
        }
    }
}
