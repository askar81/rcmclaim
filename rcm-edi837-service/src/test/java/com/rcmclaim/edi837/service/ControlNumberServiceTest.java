package com.rcmclaim.edi837.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ControlNumberService.class, ControlNumberIncrementer.class})
@TestPropertySource(properties = {
        "spring.cloud.config.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:controlnumbertest;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.properties.hibernate.default_schema=edi",
        "spring.flyway.schemas=edi",
        "spring.flyway.default-schema=edi"
})
class ControlNumberServiceTest {

    @Autowired
    private ControlNumberService controlNumberService;

    @Test
    void generatesUniqueIsaControlNumbersUnderConcurrentLoad() throws InterruptedException {
        int threadCount = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        Set<String> results = ConcurrentHashMap.newKeySet();

        for (int i = 0; i < threadCount; i++) {
            pool.submit(() -> {
                try {
                    results.add(controlNumberService.nextIsa13("CH1"));
                } finally {
                    latch.countDown();
                }
            });
        }

        boolean completed = latch.await(30, TimeUnit.SECONDS);
        pool.shutdown();

        assertThat(completed).isTrue();
        assertThat(results).hasSize(threadCount);
    }

    @Test
    void incrementsIndependentlyPerClearinghouseAndCounterType() {
        String ch1Isa1 = controlNumberService.nextIsa13("CH1");
        String ch2Isa1 = controlNumberService.nextIsa13("CH2");
        String ch1Gs1 = controlNumberService.nextGs06("CH1");
        String ch1Isa2 = controlNumberService.nextIsa13("CH1");

        assertThat(ch1Isa1).isNotEqualTo(ch2Isa1);
        assertThat(ch1Gs1).isEqualTo("000000001");
        assertThat(ch1Isa2).isNotEqualTo(ch1Isa1);
    }
}
