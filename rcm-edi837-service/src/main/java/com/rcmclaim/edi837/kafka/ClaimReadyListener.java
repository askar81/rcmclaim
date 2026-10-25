package com.rcmclaim.edi837.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rcmclaim.common.claim.ClaimStatus;
import com.rcmclaim.common.event.ClaimReadyEvent;
import com.rcmclaim.edi837.domain.EdiClaimEntity;
import com.rcmclaim.edi837.repository.EdiClaimRepository;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ClaimReadyListener {

    private static final String CORRELATION_ID_MDC_KEY = "correlationId";

    private final EdiClaimRepository repository;
    private final ObjectMapper objectMapper;

    public ClaimReadyListener(EdiClaimRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(id = "rcm-edi837-claim-ready", topics = "${rcm.kafka.topics.ready}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "claimReadyListenerContainerFactory")
    public void onClaimReady(org.apache.kafka.clients.consumer.ConsumerRecord<String, ClaimReadyEvent> record,
                              Acknowledgment acknowledgment) {
        MDC.put(CORRELATION_ID_MDC_KEY, record.key());
        try {
            storeClaim(record.value());
            acknowledgment.acknowledge();
        } finally {
            MDC.remove(CORRELATION_ID_MDC_KEY);
        }
    }

    @Transactional
    public void storeClaim(ClaimReadyEvent event) {
        if (repository.existsByClaimIdAndClaimVersion(event.claimId(), event.claimVersion())) {
            return;
        }
        String rawJson;
        try {
            rawJson = objectMapper.writeValueAsString(event.claim());
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize claim " + event.claimId(), e);
        }
        EdiClaimEntity entity = new EdiClaimEntity(
                event.claimId(), event.claimVersion(), event.claimType(), event.clearinghouse(),
                ClaimStatus.READY_FOR_837, rawJson);
        repository.save(entity);
    }
}
