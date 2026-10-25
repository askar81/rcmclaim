package com.rcmclaim.edi837.x12;

import com.rcmclaim.common.x12.X12Delimiters;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class X12WriterTest {

    private final X12Writer writer = new X12Writer(X12Delimiters.DEFAULT);

    @Test
    void joinsElementsWithElementDelimiterAndTerminatesSegment() {
        writer.segment("NM1", "41", "2", "ACME BILLING");
        assertThat(writer.toX12String()).isEqualTo("NM1*41*2*ACME BILLING~");
    }

    @Test
    void treatsNullElementsAsEmpty() {
        writer.segment("REF", null, "EI", null);
        assertThat(writer.toX12String()).isEqualTo("REF**EI*~");
    }

    @Test
    void joinsCompositeSubElementsWithComponentDelimiter() {
        assertThat(writer.composite("HC", "99215", "25")).isEqualTo("HC:99215:25");
    }

    @Test
    void tracksSegmentCountAcrossCalls() {
        writer.segment("ST", "837", "0001");
        writer.segment("BHT", "0019", "00");
        assertThat(writer.segmentCount()).isEqualTo(2);
    }

    @Test
    void appendsMultipleSegmentsInOrder() {
        writer.segment("ISA", "00");
        writer.segment("GS", "HC");
        assertThat(writer.toX12String()).isEqualTo("ISA*00~GS*HC~");
    }
}
