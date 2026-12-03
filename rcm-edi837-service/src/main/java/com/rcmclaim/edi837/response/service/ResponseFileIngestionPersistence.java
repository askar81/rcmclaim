package com.rcmclaim.edi837.response.service;

import com.rcmclaim.edi837.response.domain.ResponseFileEntity;
import com.rcmclaim.edi837.response.repository.ResponseFileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Separate bean so {@link ResponseFileIngestionService} calls this through the Spring
 * AOP proxy (self-invoking {@code @Transactional} methods on the same instance would
 * silently run without a transaction).
 */
@Component
class ResponseFileIngestionPersistence {

    private final ResponseFileRepository repository;

    ResponseFileIngestionPersistence(ResponseFileRepository repository) {
        this.repository = repository;
    }

    /** Returns false if a row already existed (idempotent skip on a rescanned/retried file). */
    @Transactional
    boolean createIfNew(String clearinghouse, String fileName, String rawContent) {
        if (repository.findByClearinghouseAndFileName(clearinghouse, fileName).isPresent()) {
            return false;
        }
        try {
            repository.save(new ResponseFileEntity(clearinghouse, fileName, rawContent));
        } catch (DataIntegrityViolationException concurrentDuplicate) {
            return false;
        }
        return true;
    }
}
