package com.rcmclaim.edi837.response.service;

import com.rcmclaim.edi837.response.domain.ResponseFileEntity;
import com.rcmclaim.edi837.response.domain.ResponseFileStatus;
import com.rcmclaim.edi837.response.domain.TransactionSetType;
import com.rcmclaim.edi837.response.repository.ResponseFileRepository;
import com.rcmclaim.edi837.response.x12.Ack999Parser;
import com.rcmclaim.edi837.response.x12.ClaimAck277CaParser;
import com.rcmclaim.edi837.response.x12.Remittance835Parser;
import com.rcmclaim.edi837.response.x12.TransactionSetDetector;
import com.rcmclaim.edi837.response.x12.X12Document;
import com.rcmclaim.edi837.response.x12.X12Reader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Step 2 of response-file processing: parses each PENDING (or retried FAILED) response
 * file's stored raw content and stages it into the type-specific table. This is the step
 * that can fail (malformed content, an unrecognized transaction set) and is independently
 * retryable from the stored raw content -- the original file doesn't need to still exist
 * on disk.
 */
@Service
public class ResponseFileStagingService {

    private static final Logger log = LoggerFactory.getLogger(ResponseFileStagingService.class);

    private final ResponseFileRepository repository;
    private final ResponseFileStagingPersistence persistence;

    public ResponseFileStagingService(ResponseFileRepository repository, ResponseFileStagingPersistence persistence) {
        this.repository = repository;
        this.persistence = persistence;
    }

    public int stagePending() {
        return stageAll(repository.findByStatus(ResponseFileStatus.PENDING));
    }

    public int retryFailed(int maxAttempts) {
        List<ResponseFileEntity> eligible = repository.findByStatus(ResponseFileStatus.FAILED).stream()
                .filter(file -> file.getRetryCount() < maxAttempts)
                .toList();
        return stageAll(eligible);
    }

    /** Resets a file to PENDING and immediately re-attempts staging, regardless of its current retry count. */
    public boolean reprocessOne(Long responseFileId) {
        ResponseFileEntity file = repository.findById(responseFileId)
                .orElseThrow(() -> new IllegalArgumentException("No response file with id " + responseFileId));
        persistence.resetForReprocessing(responseFileId);
        return stageOne(file);
    }

    private int stageAll(List<ResponseFileEntity> files) {
        int staged = 0;
        for (ResponseFileEntity file : files) {
            if (stageOne(file)) {
                staged++;
            }
        }
        return staged;
    }

    private boolean stageOne(ResponseFileEntity file) {
        TransactionSetType detectedType = TransactionSetType.UNKNOWN;
        try {
            X12Document document = X12Reader.read(file.getRawContent());
            detectedType = TransactionSetDetector.detect(document);
            switch (detectedType) {
                case ACK_999 -> persistence.stageAck999(file.getId(), Ack999Parser.parse(document, file.getId()));
                case CLAIM_ACK_277CA ->
                        persistence.stage277Ca(file.getId(), ClaimAck277CaParser.parse(document, file.getId()));
                case REMITTANCE_835 ->
                        persistence.stage835(file.getId(), Remittance835Parser.parse(document, file.getId()));
                case UNKNOWN -> throw new IllegalStateException(
                        "Unrecognized transaction set: ST01 is not 999, 277, or 835");
            }
            return true;
        } catch (Exception e) {
            log.error("Failed to stage response file {} (clearinghouse={}): {}",
                    file.getFileName(), file.getClearinghouse(), e.getMessage(), e);
            persistence.markFailed(file.getId(), detectedType, e.getMessage());
            return false;
        }
    }
}
