package com.rcmclaim.edi837.kafka;

import com.rcmclaim.common.event.ClaimReadyEvent;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableConfigurationProperties(Edi837TopicsProperties.class)
public class ClaimReadyConsumerConfig {

    @Bean
    public ConsumerFactory<String, ClaimReadyEvent> claimReadyConsumerFactory(KafkaProperties kafkaProperties) {
        Map<String, Object> props = new HashMap<>(kafkaProperties.buildConsumerProperties(null));
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ErrorHandlingDeserializer.class);
        props.put(ErrorHandlingDeserializer.KEY_DESERIALIZER_CLASS, org.apache.kafka.common.serialization.StringDeserializer.class);
        props.put(ErrorHandlingDeserializer.VALUE_DESERIALIZER_CLASS, JsonDeserializer.class);
        props.put(JsonDeserializer.TRUSTED_PACKAGES, "com.rcmclaim.common.event,com.rcmclaim.common.claim");
        props.put(JsonDeserializer.VALUE_DEFAULT_TYPE, ClaimReadyEvent.class.getName());
        return new DefaultKafkaConsumerFactory<>(props);
    }

    @Bean
    public DefaultErrorHandler claimReadyErrorHandler() {
        return new DefaultErrorHandler(new FixedBackOff(2_000L, 3));
    }

    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, ClaimReadyEvent> claimReadyListenerContainerFactory(
            ConsumerFactory<String, ClaimReadyEvent> claimReadyConsumerFactory, DefaultErrorHandler claimReadyErrorHandler) {
        ConcurrentKafkaListenerContainerFactory<String, ClaimReadyEvent> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(claimReadyConsumerFactory);
        factory.setCommonErrorHandler(claimReadyErrorHandler);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL_IMMEDIATE);
        return factory;
    }
}
