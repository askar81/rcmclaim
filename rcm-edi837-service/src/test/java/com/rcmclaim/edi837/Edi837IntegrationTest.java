package com.rcmclaim.edi837;

import com.rcmclaim.common.claim.ClaimStatus;
import com.rcmclaim.common.claim.ClaimType;
import com.rcmclaim.common.event.ClaimReadyEvent;
import com.rcmclaim.edi837.domain.EdiClaimEntity;
import com.rcmclaim.edi837.repository.EdiClaimRepository;
import com.rcmclaim.edi837.scheduler.Edi837BatchScheduler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@Testcontainers
class Edi837IntegrationTest {

    static final KafkaContainer KAFKA = new KafkaContainer(
            DockerImageName.parse("apache/kafka:3.8.0").asCompatibleSubstituteFor("confluentinc/cp-kafka"));
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    @TempDir
    static Path outputDir;

    @BeforeAll
    static void startContainers() {
        KAFKA.start();
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("edi837.clearinghouses.CH1.output-path", () -> outputDir.toString());
        registry.add("edi837.clearinghouses.CH1.archive-path", () -> outputDir.resolve("archive").toString());
        registry.add("spring.cloud.config.enabled", () -> false);
    }

    @Autowired
    private KafkaTemplate<Object, Object> kafkaTemplate;

    @Autowired
    private EdiClaimRepository claimRepository;

    @Autowired
    private Edi837BatchScheduler scheduler;

    @Test
    void claimReadyEventIsStoredThenBatchGeneratesFile() {
        ClaimReadyEvent event = new ClaimReadyEvent(
                "CLM-IT-0001", 1, ClaimType.PROFESSIONAL, "CH1", Instant.now(), ClaimFixtures.professional());

        kafkaTemplate.send("rcm.claims.ready", event.claimId(), event);

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
            Optional<EdiClaimEntity> stored = findByClaimId(event.claimId());
            assertThat(stored).isPresent();
            assertThat(stored.get().getStatus()).isEqualTo(ClaimStatus.READY_FOR_837);
        });

        scheduler.runBatch();

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
            Optional<EdiClaimEntity> stored = findByClaimId(event.claimId());
            assertThat(stored).isPresent();
            assertThat(stored.get().getStatus()).isEqualTo(ClaimStatus.FILE_GENERATED);
            assertThat(stored.get().getFileName()).isNotNull();
        });

        EdiClaimEntity generated = findByClaimId(event.claimId()).orElseThrow();
        File outputFile = outputDir.resolve(generated.getFileName()).toFile();
        assertThat(outputFile).exists();
    }

    private Optional<EdiClaimEntity> findByClaimId(String claimId) {
        return claimRepository.findByStatus(ClaimStatus.READY_FOR_837).stream()
                .filter(c -> c.getClaimId().equals(claimId))
                .findFirst()
                .or(() -> claimRepository.findByStatus(ClaimStatus.FILE_GENERATED).stream()
                        .filter(c -> c.getClaimId().equals(claimId))
                        .findFirst());
    }
}
