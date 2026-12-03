package com.rcmclaim.edi837.response.x12;

import com.rcmclaim.edi837.response.domain.Staged277CaEntity;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ClaimAck277CaParserTest {

    @Test
    void associatesClaimStatusWithThePrecedingPatientControlNumber() throws IOException {
        String raw = Files.readString(Path.of("src/test/resources/response-samples/response-277ca-accepted.txt"));
        X12Document document = X12Reader.read(raw);

        List<Staged277CaEntity> rows = ClaimAck277CaParser.parse(document, 7L);

        assertThat(rows).hasSize(1);
        Staged277CaEntity row = rows.get(0);
        assertThat(row.getResponseFileId()).isEqualTo(7L);
        assertThat(row.getPatientControlNumber()).isEqualTo("ACC500001");
        assertThat(row.getStatusCategoryCode()).isEqualTo("A2");
        assertThat(row.getStatusCode()).isEqualTo("20");
        assertThat(row.getStatusDate()).isEqualTo("20261027");
        assertThat(row.getTotalChargeAmount()).isEqualByComparingTo(new BigDecimal("285"));
    }

    @Test
    void recognizesAllThreePatientControlNumberQualifiers() {
        for (String qualifier : List.of("1K", "EJ", "D9")) {
            String raw = "ISA*00*          *00*          *ZZ*CH1RECEIVER    *ZZ*SUB12345       *261027*1405*^*00501*000000102*0*P*:~"
                    + "GS*HN*CH1RECEIVER*SUB12345*20261027*1405*000000102*X*005010X214~"
                    + "ST*277*0001*005010X214~"
                    + "REF*" + qualifier + "*ACC999~"
                    + "STC*A2:20*20261027~"
                    + "SE*4*0001~"
                    + "GE*1*000000102~"
                    + "IEA*1*000000102~";

            List<Staged277CaEntity> rows = ClaimAck277CaParser.parse(X12Reader.read(raw), 1L);
            assertThat(rows).singleElement().satisfies(row -> assertThat(row.getPatientControlNumber()).isEqualTo("ACC999"));
        }
    }

    @Test
    void leavesPatientControlNumberNullWhenNoPrecedingRefSeen() {
        String raw = "ISA*00*          *00*          *ZZ*CH1RECEIVER    *ZZ*SUB12345       *261027*1405*^*00501*000000102*0*P*:~"
                + "GS*HN*CH1RECEIVER*SUB12345*20261027*1405*000000102*X*005010X214~"
                + "ST*277*0001*005010X214~"
                + "STC*A2:20*20261027~"
                + "SE*3*0001~"
                + "GE*1*000000102~"
                + "IEA*1*000000102~";

        List<Staged277CaEntity> rows = ClaimAck277CaParser.parse(X12Reader.read(raw), 1L);
        assertThat(rows).singleElement().satisfies(row -> assertThat(row.getPatientControlNumber()).isNull());
    }
}
