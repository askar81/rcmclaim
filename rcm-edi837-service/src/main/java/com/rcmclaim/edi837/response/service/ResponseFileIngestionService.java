package com.rcmclaim.edi837.response.service;

import com.rcmclaim.edi837.config.ClearinghouseSettings;
import com.rcmclaim.edi837.config.Edi837Properties;
import com.rcmclaim.edi837.response.repository.ResponseFileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Stream;

/**
 * Step 1 of response-file processing: scans a clearinghouse's inbound folder, records
 * each new file's raw content as a PENDING row (see {@link ResponseFileStagingService}
 * for step 2), then moves the file out of the inbound folder regardless of whether it
 * was new or already recorded -- the latter case self-heals a prior run that recorded
 * the file but failed before moving it.
 */
@Service
public class ResponseFileIngestionService {

    private static final Logger log = LoggerFactory.getLogger(ResponseFileIngestionService.class);
    private static final DateTimeFormatter YEAR = DateTimeFormatter.ofPattern("yyyy");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MM");

    private final Edi837Properties properties;
    private final ResponseFileRepository repository;
    private final ResponseFileIngestionPersistence persistence;

    public ResponseFileIngestionService(Edi837Properties properties, ResponseFileRepository repository,
                                         ResponseFileIngestionPersistence persistence) {
        this.properties = properties;
        this.repository = repository;
        this.persistence = persistence;
    }

    public int ingestNewFiles(String clearinghouse) {
        ClearinghouseSettings settings = properties.settingsFor(clearinghouse);
        if (settings.getInboundPath() == null) {
            return 0;
        }
        Path inboundDir = Path.of(settings.getInboundPath());
        if (!Files.isDirectory(inboundDir)) {
            return 0;
        }

        int ingested = 0;
        List<Path> candidates;
        try (Stream<Path> files = Files.list(inboundDir)) {
            candidates = files.filter(Files::isRegularFile)
                    .filter(p -> !p.getFileName().toString().startsWith("."))
                    .sorted()
                    .limit(properties.getResponseFileBatchMaxFiles())
                    .toList();
        } catch (IOException e) {
            log.error("Failed to list inbound folder {} for clearinghouse {}", inboundDir, clearinghouse, e);
            return 0;
        }

        for (Path file : candidates) {
            try {
                if (ingestOneFile(clearinghouse, file)) {
                    ingested++;
                }
            } catch (Exception e) {
                log.error("Failed to ingest response file {} for clearinghouse {}: {}",
                        file, clearinghouse, e.getMessage(), e);
            }
        }
        return ingested;
    }

    private boolean ingestOneFile(String clearinghouse, Path file) throws IOException {
        String fileName = file.getFileName().toString();
        boolean alreadyRecorded = repository.findByClearinghouseAndFileName(clearinghouse, fileName).isPresent();

        if (!alreadyRecorded) {
            String content = Files.readString(file, StandardCharsets.US_ASCII);
            alreadyRecorded = !persistence.createIfNew(clearinghouse, fileName, content);
        }

        moveToProcessed(clearinghouse, file);
        return !alreadyRecorded;
    }

    private void moveToProcessed(String clearinghouse, Path file) throws IOException {
        ClearinghouseSettings settings = properties.settingsFor(clearinghouse);
        LocalDate now = LocalDate.now();
        Path processedDir = Path.of(settings.getInboundPath())
                .resolve("processed")
                .resolve(now.format(YEAR))
                .resolve(now.format(MONTH));
        Files.createDirectories(processedDir);
        Files.move(file, processedDir.resolve(file.getFileName()), StandardCopyOption.REPLACE_EXISTING);
    }
}
