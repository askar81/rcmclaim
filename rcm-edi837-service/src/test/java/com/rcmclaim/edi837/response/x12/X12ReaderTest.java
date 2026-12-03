package com.rcmclaim.edi837.response.x12;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class X12ReaderTest {

    @Test
    void detectsDelimitersAndParsesSegmentsFromSample999() throws IOException {
        String raw = readSample("response-999-accepted.txt");

        X12Document document = X12Reader.read(raw);

        assertThat(document.elementSeparator()).isEqualTo('*');
        assertThat(document.componentSeparator()).isEqualTo(':');
        assertThat(document.segmentTerminator()).isEqualTo('~');

        assertThat(document.segments()).extracting(X12Segment::id)
                .containsExactly("ISA", "GS", "ST", "AK1", "AK2", "AK5", "AK9", "SE", "GE", "IEA");
    }

    @Test
    void exposesElementsExcludingTheSegmentId() throws IOException {
        X12Document document = X12Reader.read(readSample("response-999-accepted.txt"));

        X12Segment ak2 = document.segments().stream().filter(s -> s.id().equals("AK2")).findFirst().orElseThrow();
        assertThat(ak2.element(0)).isEqualTo("837");
        assertThat(ak2.element(1)).isEqualTo("000000001");
    }

    @Test
    void splitsCompositeElementsByComponentSeparator() throws IOException {
        X12Document document = X12Reader.read(readSample("response-277ca-accepted.txt"));

        X12Segment stc = document.segments().stream().filter(s -> s.id().equals("STC")).findFirst().orElseThrow();
        assertThat(document.splitComponents(stc.element(0))).containsExactly("A2", "20");
    }

    @Test
    void rejectsContentNotStartingWithAFixedWidthIsaSegment() {
        assertThatThrownBy(() -> X12Reader.read("NOT_AN_ISA_SEGMENT"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> X12Reader.read(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private String readSample(String fileName) throws IOException {
        Path path = Path.of("src/test/resources/response-samples", fileName);
        return Files.readString(path);
    }
}
