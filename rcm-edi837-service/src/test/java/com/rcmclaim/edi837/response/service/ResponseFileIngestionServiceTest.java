package com.rcmclaim.edi837.response.service;

import com.rcmclaim.edi837.config.ClearinghouseSettings;
import com.rcmclaim.edi837.config.Edi837Properties;
import com.rcmclaim.edi837.response.repository.ResponseFileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResponseFileIngestionServiceTest {

    @Mock
    private ResponseFileRepository repository;

    @Mock
    private ResponseFileIngestionPersistence persistence;

    private Edi837Properties properties;
    private ResponseFileIngestionService service;

    @TempDir
    Path inboundDir;

    @BeforeEach
    void setUp() {
        properties = new Edi837Properties();
        ClearinghouseSettings settings = new ClearinghouseSettings();
        settings.setInboundPath(inboundDir.toString());
        properties.setClearinghouses(Map.of("CH1", settings));

        service = new ResponseFileIngestionService(properties, repository, persistence);
    }

    @Test
    void ingestsNewFileAndMovesItToProcessed() throws IOException {
        Files.writeString(inboundDir.resolve("response1.x12"), "ISA*...dummy content~");
        when(repository.findByClearinghouseAndFileName("CH1", "response1.x12")).thenReturn(Optional.empty());
        when(persistence.createIfNew(anyString(), anyString(), anyString())).thenReturn(true);

        int ingested = service.ingestNewFiles("CH1");

        assertThat(ingested).isEqualTo(1);
        assertThat(inboundDir.resolve("response1.x12")).doesNotExist();
        assertThat(processedPath("response1.x12")).exists();
    }

    @Test
    void alreadyRecordedFileIsNotReIngestedButStillMoved() throws IOException {
        Files.writeString(inboundDir.resolve("response1.x12"), "ISA*...dummy content~");
        when(repository.findByClearinghouseAndFileName("CH1", "response1.x12"))
                .thenReturn(Optional.of(new com.rcmclaim.edi837.response.domain.ResponseFileEntity(
                        "CH1", "response1.x12", "already stored")));

        int ingested = service.ingestNewFiles("CH1");

        assertThat(ingested).isEqualTo(0);
        verify(persistence, never()).createIfNew(anyString(), anyString(), anyString());
        assertThat(inboundDir.resolve("response1.x12")).doesNotExist();
        assertThat(processedPath("response1.x12")).exists();
    }

    @Test
    void returnsZeroWhenNoInboundPathIsConfigured() {
        ClearinghouseSettings noInbound = new ClearinghouseSettings();
        properties.setClearinghouses(Map.of("CH2", noInbound));

        assertThat(service.ingestNewFiles("CH2")).isZero();
    }

    private Path processedPath(String fileName) {
        LocalDate now = LocalDate.now();
        return inboundDir.resolve("processed")
                .resolve(now.format(DateTimeFormatter.ofPattern("yyyy")))
                .resolve(now.format(DateTimeFormatter.ofPattern("MM")))
                .resolve(fileName);
    }
}
