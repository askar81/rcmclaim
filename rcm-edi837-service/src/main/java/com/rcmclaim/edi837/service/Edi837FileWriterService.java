package com.rcmclaim.edi837.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.common.event.Claim837GeneratedEvent;
import com.rcmclaim.common.x12.X12TransactionSet;
import com.rcmclaim.edi837.config.ClearinghouseSettings;
import com.rcmclaim.edi837.config.Edi837Properties;
import com.rcmclaim.edi837.domain.EdiClaimEntity;
import com.rcmclaim.edi837.kafka.Claim837GeneratedEventPublisher;
import com.rcmclaim.edi837.x12.builder.Edi837FileBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds and writes the 837 file for one claim group, then marks the claims accordingly.
 * The file is written to disk before the DB transaction that marks claims FILE_GENERATED;
 * if that transaction fails after the file exists, {@code OutboundReconciliationJob} finds
 * and flags the orphaned file. The Claim837GeneratedEvent is published only after that
 * transaction commits, and a publish failure is logged rather than reclassifying the group
 * as failed -- the file was generated successfully; only the notification didn't go out.
 */
@Service
public class Edi837FileWriterService {

    private static final Logger log = LoggerFactory.getLogger(Edi837FileWriterService.class);
    private static final DateTimeFormatter FILE_TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ControlNumberService controlNumberService;
    private final Edi837Properties properties;
    private final ObjectMapper objectMapper;
    private final Edi837PersistenceService persistenceService;
    private final Claim837GeneratedEventPublisher eventPublisher;

    public Edi837FileWriterService(ControlNumberService controlNumberService, Edi837Properties properties,
                                    ObjectMapper objectMapper, Edi837PersistenceService persistenceService,
                                    Claim837GeneratedEventPublisher eventPublisher) {
        this.controlNumberService = controlNumberService;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.persistenceService = persistenceService;
        this.eventPublisher = eventPublisher;
    }

    public void writeGroup(ClaimGroup group) {
        try {
            List<ClaimMessage> claims = toClaimMessages(group.claims());
            ClearinghouseSettings settings = properties.settingsFor(group.clearinghouse());

            String isa13 = controlNumberService.nextIsa13(group.clearinghouse());
            String gs06 = controlNumberService.nextGs06(group.clearinghouse());
            int chunkCount = Edi837FileBuilder.chunkCount(claims.size(), properties.getMaxClaimsPerSt());
            List<String> st02PerChunk = new ArrayList<>();
            for (int i = 0; i < chunkCount; i++) {
                st02PerChunk.add(controlNumberService.nextSt02(group.clearinghouse()));
            }

            LocalDateTime now = LocalDateTime.now();
            String content = Edi837FileBuilder.build(claims, settings, isa13, gs06, st02PerChunk,
                    properties.getMaxClaimsPerSt(), now, isa13);

            X12TransactionSet txSet = X12TransactionSet.forClaimType(group.claimType());
            String fileName = txSet.filePrefix() + "_" + group.clearinghouse() + "_" + isa13 + "_"
                    + now.format(FILE_TIMESTAMP) + ".x12";

            writeAtomically(settings.getOutputPath(), fileName, content);

            BigDecimal totalCharge = claims.stream().map(ClaimMessage::totalCharge).reduce(BigDecimal.ZERO, BigDecimal::add);
            persistenceService.markGroupGenerated(group, fileName, isa13, gs06, st02PerChunk.get(0), totalCharge);

            log.info("Generated {} for {} claims (clearinghouse={}, claimType={})",
                    fileName, claims.size(), group.clearinghouse(), group.claimType());

            publishGeneratedEvents(group, fileName, isa13, gs06, st02PerChunk.get(0));
        } catch (Exception e) {
            log.error("Failed to generate 837 file for group clearinghouse={} claimType={}: {}",
                    group.clearinghouse(), group.claimType(), e.getMessage(), e);
            persistenceService.markGroupFailed(group, e.getMessage());
        }
    }

    private void publishGeneratedEvents(ClaimGroup group, String fileName, String isa13, String gs06, String st02) {
        for (EdiClaimEntity claim : group.claims()) {
            try {
                eventPublisher.publish(new Claim837GeneratedEvent(
                        claim.getClaimId(), claim.getClaimVersion(), fileName, group.clearinghouse(),
                        isa13, gs06, st02, Instant.now()));
            } catch (Exception e) {
                log.error("Generated {} but failed to publish Claim837GeneratedEvent for claim {} v{}: {}",
                        fileName, claim.getClaimId(), claim.getClaimVersion(), e.getMessage(), e);
            }
        }
    }

    private List<ClaimMessage> toClaimMessages(List<EdiClaimEntity> entities) {
        List<ClaimMessage> claims = new ArrayList<>();
        for (EdiClaimEntity entity : entities) {
            try {
                claims.add(objectMapper.readValue(entity.getRawJson(), ClaimMessage.class));
            } catch (Exception e) {
                throw new IllegalStateException("Failed to deserialize stored claim " + entity.getClaimId(), e);
            }
        }
        return claims;
    }

    private void writeAtomically(String outputDir, String fileName, String content) throws IOException {
        Path dir = Path.of(outputDir);
        Files.createDirectories(dir);
        Path tmp = dir.resolve(fileName + ".tmp");
        Path finalPath = dir.resolve(fileName);
        try (FileChannel channel = FileChannel.open(tmp,
                StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
            channel.write(ByteBuffer.wrap(content.getBytes(StandardCharsets.US_ASCII)));
            channel.force(true);
        }
        Files.move(tmp, finalPath, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }
}
