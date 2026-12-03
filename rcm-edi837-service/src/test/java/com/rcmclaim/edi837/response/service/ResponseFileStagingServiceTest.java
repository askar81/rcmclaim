package com.rcmclaim.edi837.response.service;

import com.rcmclaim.edi837.response.domain.ResponseFileEntity;
import com.rcmclaim.edi837.response.domain.ResponseFileStatus;
import com.rcmclaim.edi837.response.domain.Staged999Entity;
import com.rcmclaim.edi837.response.domain.TransactionSetType;
import com.rcmclaim.edi837.response.repository.ResponseFileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResponseFileStagingServiceTest {

    @Mock
    private ResponseFileRepository repository;

    @Mock
    private ResponseFileStagingPersistence persistence;

    private ResponseFileStagingService service;
    private String valid999Content;

    @BeforeEach
    void setUp() throws IOException {
        service = new ResponseFileStagingService(repository, persistence);
        valid999Content = Files.readString(Path.of("src/test/resources/response-samples/response-999-accepted.txt"));
    }

    @Test
    void stagePendingParsesValidFileAndDelegatesToPersistence() {
        ResponseFileEntity file = pendingFile(1L, valid999Content);
        when(repository.findByStatus(ResponseFileStatus.PENDING)).thenReturn(List.of(file));

        int staged = service.stagePending();

        assertThat(staged).isEqualTo(1);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Staged999Entity>> captor = ArgumentCaptor.forClass(List.class);
        verify(persistence).stageAck999(eq(1L), captor.capture());
        assertThat(captor.getValue()).hasSize(1);
        verify(persistence, never()).markFailed(any(), any(), any());
    }

    @Test
    void malformedContentIsMarkedFailedNotThrown() {
        ResponseFileEntity file = pendingFile(2L, "NOT_VALID_X12");
        when(repository.findByStatus(ResponseFileStatus.PENDING)).thenReturn(List.of(file));

        int staged = service.stagePending();

        assertThat(staged).isEqualTo(0);
        verify(persistence).markFailed(eq(2L), eq(TransactionSetType.UNKNOWN), any());
    }

    @Test
    void unrecognizedTransactionSetIsMarkedFailed() {
        String unknownType = valid999Content.replace("ST*999*0001*005010X231A1~", "ST*837*0001*005010X222A1~");
        ResponseFileEntity file = pendingFile(3L, unknownType);
        when(repository.findByStatus(ResponseFileStatus.PENDING)).thenReturn(List.of(file));

        service.stagePending();

        verify(persistence).markFailed(eq(3L), eq(TransactionSetType.UNKNOWN), any());
    }

    @Test
    void retryFailedOnlyIncludesFilesUnderTheAttemptLimit() {
        ResponseFileEntity underLimit = failedFile(4L, valid999Content, 1);
        ResponseFileEntity atLimit = failedFile(5L, valid999Content, 3);
        when(repository.findByStatus(ResponseFileStatus.FAILED)).thenReturn(List.of(underLimit, atLimit));

        int staged = service.retryFailed(3);

        assertThat(staged).isEqualTo(1);
        verify(persistence).stageAck999(eq(4L), any());
        verify(persistence, never()).stageAck999(eq(5L), any());
    }

    @Test
    void reprocessOneResetsThenStagesRegardlessOfPriorState() {
        ResponseFileEntity file = failedFile(6L, valid999Content, 5);
        when(repository.findById(6L)).thenReturn(Optional.of(file));

        boolean result = service.reprocessOne(6L);

        assertThat(result).isTrue();
        verify(persistence).resetForReprocessing(6L);
        verify(persistence).stageAck999(eq(6L), any());
    }

    private ResponseFileEntity pendingFile(long id, String rawContent) {
        ResponseFileEntity file = new ResponseFileEntity("CH1", "file-" + id + ".x12", rawContent);
        file.setId(id);
        return file;
    }

    private ResponseFileEntity failedFile(long id, String rawContent, int retryCount) {
        ResponseFileEntity file = pendingFile(id, rawContent);
        for (int i = 0; i < retryCount; i++) {
            file.markFailed(TransactionSetType.UNKNOWN, "previous failure");
        }
        return file;
    }
}
