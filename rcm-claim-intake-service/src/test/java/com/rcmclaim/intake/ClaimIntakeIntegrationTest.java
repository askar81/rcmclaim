package com.rcmclaim.intake;

import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.common.claim.ClaimStatus;
import com.rcmclaim.intake.repository.ClaimRepository;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Testcontainers
class ClaimIntakeIntegrationTest {

    static final KafkaContainer KAFKA = new KafkaContainer(
            DockerImageName.parse("apache/kafka:3.8.0").asCompatibleSubstituteFor("confluentinc/cp-kafka"));
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @BeforeAll
    static void startContainers() {
        KAFKA.start();
        POSTGRES.start();
    }

    @AfterAll
    static void stopContainers() {
        KAFKA.stop();
        POSTGRES.stop();
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.cloud.config.enabled", () -> false);
    }

    @Autowired
    private KafkaTemplate<Object, Object> kafkaTemplate;

    @Autowired
    private ClaimRepository claimRepository;

    @Test
    void validClaimIsSavedReadyForEdiAndReadyEventIsPublished() {
        ClaimMessage claim = TestClaims.professional();

        kafkaTemplate.send("rcm.claims.inbound", claim.claimId(), claim);

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
            Optional<com.rcmclaim.intake.domain.ClaimEntity> saved =
                    claimRepository.findTopByClaimIdOrderByClaimVersionDesc(claim.claimId());
            assertThat(saved).isPresent();
            assertThat(saved.get().getStatus()).isEqualTo(ClaimStatus.READY_FOR_837);
        });
    }

    @Test
    void invalidClaimIsRejectedAndSentToDlq() {
        ClaimMessage badClaim = withMismatchedTotal(TestClaims.professional(), "CLM-TEST-BAD-0001");

        try (Consumer<String, byte[]> dlqConsumer = createDlqConsumer()) {
            dlqConsumer.subscribe(List.of("rcm.claims.inbound.dlq"));

            kafkaTemplate.send("rcm.claims.inbound", badClaim.claimId(), badClaim);

            await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
                Optional<com.rcmclaim.intake.domain.ClaimEntity> saved =
                        claimRepository.findTopByClaimIdOrderByClaimVersionDesc(badClaim.claimId());
                assertThat(saved).isPresent();
                assertThat(saved.get().getStatus()).isEqualTo(ClaimStatus.REJECTED);
            });

            ConsumerRecords<String, byte[]> records = KafkaTestUtils.getRecords(dlqConsumer, Duration.ofSeconds(15));
            assertThat(records.count()).isGreaterThan(0);
            ConsumerRecord<String, byte[]> dltRecord = records.iterator().next();
            assertThat(dltRecord.headers().lastHeader(KafkaHeaders.DLT_ORIGINAL_TOPIC)).isNotNull();
            assertThat(dltRecord.headers().lastHeader(KafkaHeaders.DLT_EXCEPTION_MESSAGE)).isNotNull();
        }
    }

    private Consumer<String, byte[]> createDlqConsumer() {
        Map<String, Object> props = KafkaTestUtils.consumerProps(KAFKA.getBootstrapServers(), "dlq-test-group", "true");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        return new org.apache.kafka.clients.consumer.KafkaConsumer<>(props);
    }

    private static ClaimMessage withMismatchedTotal(ClaimMessage base, String claimId) {
        return new ClaimMessage(
                claimId, base.claimVersion(), base.claimType(), base.frequencyCode(), base.originalClaimNumber(),
                base.clearinghouse(), base.submitter(), base.receiver(), base.billingProvider(), base.renderingProvider(),
                base.referringProvider(), base.serviceFacility(), base.payToProvider(), base.subscriber(), base.patient(),
                base.payer(), base.claimFilingIndicator(), base.patientControlNumber(), new java.math.BigDecimal("1.00"),
                base.placeOfService(), base.serviceDateFrom(), base.serviceDateTo(), base.priorAuthNumber(),
                base.institutional(), base.diagnoses(), base.serviceLines(), base.otherPayers());
    }
}
