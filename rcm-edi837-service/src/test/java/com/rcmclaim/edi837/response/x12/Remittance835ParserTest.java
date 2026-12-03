package com.rcmclaim.edi837.response.x12;

import com.rcmclaim.edi837.response.domain.Staged835Entity;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class Remittance835ParserTest {

    @Test
    void extractsOneRowPerClpSegment() throws IOException {
        String raw = Files.readString(Path.of("src/test/resources/response-samples/response-835-paid.txt"));
        X12Document document = X12Reader.read(raw);

        List<Staged835Entity> rows = Remittance835Parser.parse(document, 9L);

        assertThat(rows).hasSize(1);
        Staged835Entity row = rows.get(0);
        assertThat(row.getResponseFileId()).isEqualTo(9L);
        assertThat(row.getPatientControlNumber()).isEqualTo("ACC500001");
        assertThat(row.getClaimStatusCode()).isEqualTo("1");
        assertThat(row.getTotalChargeAmount()).isEqualByComparingTo(new BigDecimal("285"));
        assertThat(row.getPaidAmount()).isEqualByComparingTo(new BigDecimal("200"));
        assertThat(row.getPatientResponsibilityAmount()).isEqualByComparingTo(new BigDecimal("25"));
        assertThat(row.getPayerClaimControlNumber()).isEqualTo("998877665544");
    }

    @Test
    void handlesMultipleClaimsInOneRemittance() {
        String raw = "ISA*00*          *00*          *ZZ*MEDICAREPARTB  *ZZ*SUB12345       *261027*1410*^*00501*000000103*0*P*:~"
                + "GS*HP*MEDICAREPARTB*SUB12345*20261027*1410*000000103*X*005010X221A1~"
                + "ST*835*0001*005010X221A1~"
                + "CLP*ACC500001*1*285*200*25*MB*998877665544~"
                + "CLP*ACC500002*4*100*0*0*MB*998877665545~"
                + "SE*4*0001~"
                + "GE*1*000000103~"
                + "IEA*1*000000103~";

        List<Staged835Entity> rows = Remittance835Parser.parse(X12Reader.read(raw), 1L);

        assertThat(rows).hasSize(2);
        assertThat(rows.get(1).getPatientControlNumber()).isEqualTo("ACC500002");
        assertThat(rows.get(1).getClaimStatusCode()).isEqualTo("4");
        assertThat(rows.get(1).getPaidAmount()).isEqualByComparingTo(BigDecimal.ZERO);
    }
}
