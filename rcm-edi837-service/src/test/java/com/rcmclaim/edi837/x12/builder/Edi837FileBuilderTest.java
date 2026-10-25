package com.rcmclaim.edi837.x12.builder;

import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.edi837.ClaimFixtures;
import com.rcmclaim.edi837.TestSettings;
import com.rcmclaim.edi837.config.ClearinghouseSettings;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class Edi837FileBuilderTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 2, 18, 9, 30);
    private final ClearinghouseSettings settings = TestSettings.ch1();

    @Test
    void writesEnvelopeWithGivenControlNumbers() {
        String x12 = build(List.of(ClaimFixtures.professional()), "000000001", "000000002", List.of("0001"));

        assertThat(x12).startsWith("ISA*00*");
        assertThat(x12).contains("*000000001*0*T*:~");
        assertThat(x12).contains("GS*HC*SUB12345*CH1RECEIVER*20260218*0930*000000002*X*005010X222A1~");
        assertThat(x12).contains("ST*837*0001*005010X222A1~");
        assertThat(x12).endsWith("IEA*1*000000001~");
    }

    @Test
    void se01CountsAllSegmentsFromStThroughSeInclusive() {
        String x12 = build(List.of(ClaimFixtures.professional()), "000000001", "000000002", List.of("0001"));
        String seLine = extractSegment(x12, "SE");
        int declaredCount = Integer.parseInt(seLine.split("\\*")[1]);

        int stIndex = x12.indexOf("ST*837");
        int seIndex = x12.indexOf("SE*", stIndex);
        String stToSe = x12.substring(stIndex, seIndex + seLine.length() + 1);
        long actualCount = stToSe.chars().filter(c -> c == '~').count();

        assertThat(declaredCount).isEqualTo((int) actualCount);
    }

    @Test
    void ge01CountsTransactionSetsInGroup() {
        String x12 = build(List.of(ClaimFixtures.professional()), "000000001", "000000002", List.of("0001"));
        assertThat(extractSegment(x12, "GE")).isEqualTo("GE*1*000000002~");
    }

    @Test
    void professionalClaimUsesAbkAbfQualifiersAndSv1Lines() {
        String x12 = build(List.of(ClaimFixtures.professional()), "000000001", "000000002", List.of("0001"));

        assertThat(x12).contains("HI*ABK:N183*ABF:E1122~");
        assertThat(x12).contains("SV1*HC:99215*210*UN*1***1:2~");
        assertThat(x12).contains("SV1*HC:80053*75*UN*1***1~");
    }

    @Test
    void institutionalClaimUsesBkBfQualifiersCl1AndSv2Lines() {
        String x12 = build(List.of(ClaimFixtures.institutional()), "000000001", "000000002", List.of("0001"));

        assertThat(x12).contains("HI*BK:I2111*BF:E785*BF:I10~");
        assertThat(x12).contains("CL1*1*7*01~");
        assertThat(x12).contains("DTP*435*D8*20260301~");
        assertThat(x12).contains("DTP*434*RD8*20260301-20260305~");
        assertThat(x12).contains("SV2*0120**6000*UN*4~");
    }

    @Test
    void distinctPatientProducesPatientHlLoop() {
        String x12 = build(List.of(ClaimFixtures.professionalWithDistinctPatient()), "000000001", "000000002", List.of("0001"));

        assertThat(x12).contains("*23*0~");
        assertThat(x12).contains("NM1*QC*1*MOORE*ALEX~");
        assertThat(x12).contains("PAT*19~");
    }

    @Test
    void chunksClaimsAcrossMultipleTransactionSetsWhenOverLimit() {
        ClaimMessage claim = ClaimFixtures.professional();
        String x12 = Edi837FileBuilder.build(List.of(claim, claim, claim), settings,
                "000000001", "000000002", List.of("0001", "0002"), 2, NOW, "000000001");

        assertThat(x12).contains("ST*837*0001*005010X222A1~");
        assertThat(x12).contains("ST*837*0002*005010X222A1~");
        assertThat(extractSegment(x12, "GE")).isEqualTo("GE*2*000000002~");
    }

    private String build(List<ClaimMessage> claims, String isa13, String gs06, List<String> st02List) {
        return Edi837FileBuilder.build(claims, settings, isa13, gs06, st02List, 5000, NOW, isa13);
    }

    private String extractSegment(String x12, String segmentId) {
        Pattern pattern = Pattern.compile(Pattern.quote(segmentId) + "\\*[^~]*~");
        Matcher matcher = pattern.matcher(x12);
        if (!matcher.find()) {
            throw new AssertionError("Segment " + segmentId + " not found in: " + x12);
        }
        return matcher.group();
    }
}
