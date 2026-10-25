package com.rcmclaim.edi837.x12.builder;

import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.edi837.ClaimFixtures;
import com.rcmclaim.edi837.TestSettings;
import com.rcmclaim.edi837.config.ClearinghouseSettings;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Compares generated 837P, 837I and subscriber-not-patient output against fixtures in
 * src/test/resources/golden, ignoring dates and control numbers (the envelope/BHT/trailer
 * segments that carry them are normalized before comparison). If a golden file does not
 * yet exist, this test records the current output as the new baseline instead of failing --
 * delete the file and rerun to intentionally re-record it after a verified format change.
 */
class GoldenFileTest {

    private static final Path GOLDEN_DIR = Path.of("src/test/resources/golden");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 2, 18, 9, 30);

    private final ClearinghouseSettings settings = TestSettings.ch1();

    @Test
    void professional837MatchesGolden() throws IOException {
        compareToGolden("837p-professional.x12", ClaimFixtures.professional());
    }

    @Test
    void institutional837MatchesGolden() throws IOException {
        compareToGolden("837i-institutional.x12", ClaimFixtures.institutional());
    }

    @Test
    void professionalSubscriberNotPatientMatchesGolden() throws IOException {
        compareToGolden("837p-subscriber-not-patient.x12", ClaimFixtures.professionalWithDistinctPatient());
    }

    private void compareToGolden(String fileName, ClaimMessage claim) throws IOException {
        String actual = Edi837FileBuilder.build(List.of(claim), settings,
                "000000001", "000000002", List.of("0001"), 5000, NOW, "000000001");
        String normalizedActual = normalize(actual);

        Path goldenFile = GOLDEN_DIR.resolve(fileName);
        if (Files.notExists(goldenFile)) {
            Files.createDirectories(GOLDEN_DIR);
            Files.writeString(goldenFile, normalizedActual);
            return;
        }

        String expected = Files.readString(goldenFile);
        assertThat(normalizedActual).isEqualTo(expected);
    }

    private static final List<String> DYNAMIC_SEGMENT_IDS = List.of("ISA", "GS", "ST", "BHT", "SE", "GE", "IEA");

    /**
     * Replaces whole segments whose segment ID carries dates/control numbers with a fixed
     * placeholder. Segment-aware (splits on '~') rather than a plain substring regex, since
     * a naive {@code "ST\*...~"} pattern also matches inside ordinary data like "TEST*" or
     * "100 MAIN ST*".
     */
    private String normalize(String x12) {
        String[] segments = x12.split("~", -1);
        StringBuilder result = new StringBuilder();
        for (String segment : segments) {
            if (segment.isEmpty()) {
                continue;
            }
            String segmentId = segment.split("\\*", 2)[0];
            if (DYNAMIC_SEGMENT_IDS.contains(segmentId)) {
                result.append(segmentId).append("*NORMALIZED~");
            } else {
                result.append(segment).append("~");
            }
        }
        return result.toString();
    }
}
