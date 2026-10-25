package com.rcmclaim.intake.kafka;

import com.rcmclaim.common.event.ClaimReadyEvent;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@EnableConfigurationProperties(KafkaTopicsProperties.class)
public class ClaimEventPublisher {

    private final KafkaTemplate<Object, Object> kafkaTemplate;
    private final KafkaTopicsProperties topics;

    public ClaimEventPublisher(KafkaTemplate<Object, Object> kafkaTemplate, KafkaTopicsProperties topics) {
        this.kafkaTemplate = kafkaTemplate;
        this.topics = topics;
    }

    public void publishReady(ClaimReadyEvent event) {
        kafkaTemplate.send(topics.getReady(), event.claimId(), event);
    }
}
