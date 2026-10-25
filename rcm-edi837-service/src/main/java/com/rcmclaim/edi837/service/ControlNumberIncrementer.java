package com.rcmclaim.edi837.service;

import com.rcmclaim.edi837.domain.ControlNumberEntity;
import com.rcmclaim.edi837.repository.ControlNumberRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Separate bean so {@link ControlNumberService} calls it through the Spring AOP proxy
 * (a self-invoked {@code @Transactional} method on the same instance would silently
 * run without a new transaction).
 */
@Component
class ControlNumberIncrementer {

    private static final long MAX_9_DIGIT = 999_999_999L;

    private final ControlNumberRepository repository;

    ControlNumberIncrementer(ControlNumberRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    long increment(String id, String clearinghouse, String counterType) {
        ControlNumberEntity entity = repository.findByIdForUpdate(id)
                .orElseGet(() -> repository.saveAndFlush(new ControlNumberEntity(id, clearinghouse, counterType, 0L)));
        long next = entity.getCurrentValue() + 1;
        if (next > MAX_9_DIGIT) {
            next = 1;
        }
        entity.setCurrentValue(next);
        repository.save(entity);
        return next;
    }
}
