package com.rcmclaim.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.rcmclaim.common.claim.Address;
import com.rcmclaim.common.claim.BillingProvider;
import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.common.claim.ClaimType;
import com.rcmclaim.common.claim.Diagnosis;
import com.rcmclaim.common.claim.Payer;
import com.rcmclaim.common.claim.Receiver;
import com.rcmclaim.common.claim.ServiceLine;
import com.rcmclaim.common.claim.Submitter;
import com.rcmclaim.common.claim.Subscriber;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ClaimMessageJsonTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void roundTripsThroughJson() throws Exception {
        ClaimMessage claim = new ClaimMessage(
                "CLM-2026-000123", 1, ClaimType.PROFESSIONAL, "1", null, "CH1",
                new Submitter("ACME BILLING", "SUB12345", "EDI DESK", "8005551234"),
                new Receiver("CLEARINGHOUSE1", "CH1RECEIVER"),
                new BillingProvider("GENERAL HOSPITAL TEST", "1234567893", "123456789", "207Q00000X",
                        new Address("100 MAIN ST", null, "SPRINGFIELD", "IL", "627010001")),
                null, null, null, null,
                new Subscriber("003582813204", "GRP11505", "18", "MOORE", "KEVIN",
                        LocalDate.of(1953, 12, 20), "M",
                        new Address("9947 SUNSET AVE", null, "GREENVILLE", "SC", "29681")),
                null,
                new Payer("MEDICARE PART B", "00004", new Address("PO BOX 4004", null, "BALTIMORE", "MD", "21244")),
                "MB", "ACC500001", new BigDecimal("285.00"), "11",
                LocalDate.of(2026, 2, 17), LocalDate.of(2026, 2, 17), null,
                null,
                List.of(new Diagnosis("N18.3", 1), new Diagnosis("E11.22", 2)),
                List.of(new ServiceLine(1, "99215", List.of(), null, new BigDecimal("210.00"), BigDecimal.ONE, "UN",
                                LocalDate.of(2026, 2, 17), List.of(1, 2), null),
                        new ServiceLine(2, "80053", List.of(), null, new BigDecimal("75.00"), BigDecimal.ONE, "UN",
                                LocalDate.of(2026, 2, 17), List.of(1), null)),
                List.of()
        );

        String json = objectMapper.writeValueAsString(claim);
        ClaimMessage roundTripped = objectMapper.readValue(json, ClaimMessage.class);

        assertThat(roundTripped).isEqualTo(claim);
    }
}
