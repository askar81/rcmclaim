package com.rcmclaim.intake.kafka;

import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.intake.service.ClaimIntakeService;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class ClaimInboundListener {

    private static final String CORRELATION_ID_MDC_KEY = "correlationId";

    private final ClaimIntakeService claimIntakeService;

    public ClaimInboundListener(ClaimIntakeService claimIntakeService) {
        this.claimIntakeService = claimIntakeService;
    }

    @KafkaListener(id = "rcm-claim-intake", topics = "${rcm.kafka.topics.inbound}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "claimListenerContainerFactory")
    public void onClaim(ConsumerRecord<String, ClaimMessage> record, Acknowledgment acknowledgment) {
        MDC.put(CORRELATION_ID_MDC_KEY, record.key() != null ? record.key() : record.value().claimId());
        try {
            claimIntakeService.processInboundClaim(record.value());
            acknowledgment.acknowledge();
        } finally {
            MDC.remove(CORRELATION_ID_MDC_KEY);
        }
    }
}
