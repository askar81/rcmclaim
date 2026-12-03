package com.rcmclaim.edi837.response.x12;

import com.rcmclaim.edi837.response.domain.TransactionSetType;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionSetDetectorTest {

    @Test
    void detects999() throws IOException {
        assertThat(detect("response-999-accepted.txt")).isEqualTo(TransactionSetType.ACK_999);
    }

    @Test
    void detects277Ca() throws IOException {
        assertThat(detect("response-277ca-accepted.txt")).isEqualTo(TransactionSetType.CLAIM_ACK_277CA);
    }

    @Test
    void detects835() throws IOException {
        assertThat(detect("response-835-paid.txt")).isEqualTo(TransactionSetType.REMITTANCE_835);
    }

    @Test
    void returnsUnknownWhenNoStSegmentPresent() {
        X12Document empty = new X12Document('*', ':', '~', java.util.List.of());
        assertThat(TransactionSetDetector.detect(empty)).isEqualTo(TransactionSetType.UNKNOWN);
    }

    private TransactionSetType detect(String fileName) throws IOException {
        String raw = Files.readString(Path.of("src/test/resources/response-samples", fileName));
        return TransactionSetDetector.detect(X12Reader.read(raw));
    }
}
