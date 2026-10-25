package com.rcmclaim.edi837.kafka;

import com.rcmclaim.common.event.Claim837GeneratedEvent;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@EnableConfigurationProperties(Edi837TopicsProperties.class)
public class Claim837GeneratedEventPublisher {

    private final KafkaTemplate<Object, Object> kafkaTemplate;
    private final Edi837TopicsProperties topics;

    public Claim837GeneratedEventPublisher(KafkaTemplate<Object, Object> kafkaTemplate, Edi837TopicsProperties topics) {
        this.kafkaTemplate = kafkaTemplate;
        this.topics = topics;
    }

    public void publish(Claim837GeneratedEvent event) {
        kafkaTemplate.send(topics.getGenerated(), event.claimId(), event);
    }
}
