package com.rcmclaim.edi837.response.x12;

import com.rcmclaim.edi837.response.domain.Staged999Entity;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class Ack999ParserTest {

    @Test
    void parsesOneRowPerAckedTransactionSetWithGroupLevelAckCodeApplied() throws IOException {
        String raw = Files.readString(Path.of("src/test/resources/response-samples/response-999-accepted.txt"));
        X12Document document = X12Reader.read(raw);

        List<Staged999Entity> rows = Ack999Parser.parse(document, 42L);

        assertThat(rows).hasSize(1);
        Staged999Entity row = rows.get(0);
        assertThat(row.getResponseFileId()).isEqualTo(42L);
        assertThat(row.getFunctionalGroupControlNumber()).isEqualTo("000000001");
        assertThat(row.getTransactionSetIdentifierCode()).isEqualTo("837");
        assertThat(row.getTransactionSetControlNumber()).isEqualTo("000000001");
        assertThat(row.getTransactionSetAckCode()).isEqualTo("A");
        assertThat(row.getGroupAckCode()).isEqualTo("A");
        assertThat(row.getSyntaxErrorCodes()).isNull();
    }

    @Test
    void joinsAk5ErrorCodesWhenTransactionSetIsRejected() {
        String raw = "ISA*00*          *00*          *ZZ*CH1RECEIVER    *ZZ*SUB12345       *261027*1400*^*00501*000000101*0*P*:~"
                + "GS*FA*CH1RECEIVER*SUB12345*20261027*1400*000000101*X*005010X231A1~"
                + "ST*999*0001*005010X231A1~"
                + "AK1*HC*000000001~"
                + "AK2*837*000000001~"
                + "AK5*R*5*8~"
                + "AK9*R*1*0*1~"
                + "SE*6*0001~"
                + "GE*1*000000101~"
                + "IEA*1*000000101~";

        List<Staged999Entity> rows = Ack999Parser.parse(X12Reader.read(raw), 1L);

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).getTransactionSetAckCode()).isEqualTo("R");
        assertThat(rows.get(0).getSyntaxErrorCodes()).isEqualTo("5,8");
        assertThat(rows.get(0).getGroupAckCode()).isEqualTo("R");
    }
}
