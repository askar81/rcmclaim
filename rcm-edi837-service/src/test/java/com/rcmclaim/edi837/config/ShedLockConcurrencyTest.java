package com.rcmclaim.edi837.config;

import net.javacrumbs.shedlock.core.LockConfiguration;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import javax.sql.DataSource;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Simulates two scheduler instances racing for the same ShedLock by having two threads
 * try to acquire the same lock name concurrently against the real lock table. Exactly
 * one must win -- this is the mechanism {@code Edi837BatchScheduler} relies on to
 * guarantee only one instance runs a given batch.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.cloud.config.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:shedlocktest;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.properties.hibernate.default_schema=edi",
        "spring.flyway.schemas=edi",
        "spring.flyway.default-schema=edi"
})
class ShedLockConcurrencyTest {

    @Autowired
    private DataSource dataSource;

    @Test
    void onlyOneOfTwoConcurrentInstancesAcquiresTheSameLock() throws InterruptedException {
        LockProvider lockProvider = new JdbcTemplateLockProvider(
                JdbcTemplateLockProvider.Configuration.builder()
                        .withJdbcTemplate(new JdbcTemplate(dataSource))
                        .usingDbTime()
                        .withTableName("edi.shedlock")
                        .build());

        LockConfiguration lockConfig = new LockConfiguration(
                Instant.now(), "edi837-batch-test", Duration.ofMinutes(10), Duration.ZERO);

        int instanceCount = 2;
        ExecutorService pool = Executors.newFixedThreadPool(instanceCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(instanceCount);
        AtomicInteger acquiredCount = new AtomicInteger(0);

        for (int i = 0; i < instanceCount; i++) {
            pool.submit(() -> {
                try {
                    startLatch.await();
                    lockProvider.lock(lockConfig).ifPresent(lock -> {
                        acquiredCount.incrementAndGet();
                        lock.unlock();
                    });
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        boolean completed = doneLatch.await(30, TimeUnit.SECONDS);
        pool.shutdown();

        assertThat(completed).isTrue();
        assertThat(acquiredCount.get()).isEqualTo(1);
    }
}
