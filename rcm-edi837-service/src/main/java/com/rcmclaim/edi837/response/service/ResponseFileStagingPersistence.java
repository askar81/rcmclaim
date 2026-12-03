package com.rcmclaim.edi837.response.service;

import com.rcmclaim.edi837.response.domain.ResponseFileEntity;
import com.rcmclaim.edi837.response.domain.Staged277CaEntity;
import com.rcmclaim.edi837.response.domain.Staged835Entity;
import com.rcmclaim.edi837.response.domain.Staged999Entity;
import com.rcmclaim.edi837.response.domain.TransactionSetType;
import com.rcmclaim.edi837.response.repository.ResponseFileRepository;
import com.rcmclaim.edi837.response.repository.Staged277CaRepository;
import com.rcmclaim.edi837.response.repository.Staged835Repository;
import com.rcmclaim.edi837.response.repository.Staged999Repository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Separate bean so {@link ResponseFileStagingService} calls these through the Spring AOP
 * proxy. Each stage* method inserts the parsed staging rows and marks the response file
 * STAGED within one transaction, so a failure partway through can never leave staging
 * rows committed without the file being marked STAGED (which would otherwise duplicate
 * those rows on the next retry).
 */
@Component
class ResponseFileStagingPersistence {

    private final ResponseFileRepository responseFileRepository;
    private final Staged999Repository staged999Repository;
    private final Staged277CaRepository staged277CaRepository;
    private final Staged835Repository staged835Repository;

    ResponseFileStagingPersistence(ResponseFileRepository responseFileRepository,
                                    Staged999Repository staged999Repository,
                                    Staged277CaRepository staged277CaRepository,
                                    Staged835Repository staged835Repository) {
        this.responseFileRepository = responseFileRepository;
        this.staged999Repository = staged999Repository;
        this.staged277CaRepository = staged277CaRepository;
        this.staged835Repository = staged835Repository;
    }

    @Transactional
    void stageAck999(Long fileId, List<Staged999Entity> rows) {
        staged999Repository.saveAll(rows);
        markStaged(fileId, TransactionSetType.ACK_999);
    }

    @Transactional
    void stage277Ca(Long fileId, List<Staged277CaEntity> rows) {
        staged277CaRepository.saveAll(rows);
        markStaged(fileId, TransactionSetType.CLAIM_ACK_277CA);
    }

    @Transactional
    void stage835(Long fileId, List<Staged835Entity> rows) {
        staged835Repository.saveAll(rows);
        markStaged(fileId, TransactionSetType.REMITTANCE_835);
    }

    @Transactional
    void markFailed(Long fileId, TransactionSetType detectedType, String errorMessage) {
        ResponseFileEntity file = responseFileRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("No response file with id " + fileId));
        file.markFailed(detectedType, errorMessage);
        responseFileRepository.save(file);
    }

    @Transactional
    void resetForReprocessing(Long fileId) {
        ResponseFileEntity file = responseFileRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("No response file with id " + fileId));
        file.resetForReprocessing();
        responseFileRepository.save(file);
    }

    private void markStaged(Long fileId, TransactionSetType type) {
        ResponseFileEntity file = responseFileRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("No response file with id " + fileId));
        file.markStaged(type);
        responseFileRepository.save(file);
    }
}
