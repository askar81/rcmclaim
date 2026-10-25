package com.rcmclaim.intake;

import com.rcmclaim.common.claim.Address;
import com.rcmclaim.common.claim.BillingProvider;
import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.common.claim.ClaimType;
import com.rcmclaim.common.claim.Diagnosis;
import com.rcmclaim.common.claim.Institutional;
import com.rcmclaim.common.claim.Payer;
import com.rcmclaim.common.claim.Receiver;
import com.rcmclaim.common.claim.RenderingProvider;
import com.rcmclaim.common.claim.ServiceLine;
import com.rcmclaim.common.claim.Submitter;
import com.rcmclaim.common.claim.Subscriber;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Builders for valid baseline claims, mirroring samples/claim-professional.json and claim-institutional.json. */
public final class TestClaims {

    public static final String VALID_BILLING_NPI = "1234567893";
    public static final String VALID_RENDERING_NPI = "1234567893";

    private TestClaims() {
    }

    public static ClaimMessage professional() {
        return new ClaimMessage(
                "CLM-TEST-0001", 1, ClaimType.PROFESSIONAL, "1", null, "CH1",
                new Submitter("ACME BILLING", "SUB12345", "EDI DESK", "8005551234"),
                new Receiver("CLEARINGHOUSE1", "CH1RECEIVER"),
                new BillingProvider("GENERAL HOSPITAL TEST", VALID_BILLING_NPI, "123456789", "207Q00000X",
                        new Address("100 MAIN ST", null, "SPRINGFIELD", "IL", "627010001")),
                new RenderingProvider("REYES", "ELENA", VALID_RENDERING_NPI, "207R00000X"),
                null, null, null,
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
    }

    public static ClaimMessage institutional() {
        return new ClaimMessage(
                "CLM-TEST-0002", 1, ClaimType.INSTITUTIONAL, "1", null, "CH1",
                new Submitter("ACME BILLING", "SUB12345", "EDI DESK", "8005551234"),
                new Receiver("CLEARINGHOUSE1", "CH1RECEIVER"),
                new BillingProvider("GENERAL HOSPITAL TEST", VALID_BILLING_NPI, "123456789", "282N00000X",
                        new Address("100 MAIN ST", null, "SPRINGFIELD", "IL", "627010001")),
                null, null, null, null,
                new Subscriber("003582813204", "GRP11505", "18", "MOORE", "KEVIN",
                        LocalDate.of(1953, 12, 20), "M",
                        new Address("9947 SUNSET AVE", null, "GREENVILLE", "SC", "29681")),
                null,
                new Payer("MEDICARE PART A", "00004", new Address("PO BOX 4004", null, "BALTIMORE", "MD", "21244")),
                "MA", "ACC500002", new BigDecimal("6000.00"), "21",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 5), null,
                new Institutional("111", LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 5), "1", "7", "01"),
                List.of(new Diagnosis("I2111", 1)),
                List.of(new ServiceLine(1, null, List.of(), "0120", new BigDecimal("6000.00"), new BigDecimal("4"),
                        "UN", LocalDate.of(2026, 3, 1), List.of(1), null)),
                List.of()
        );
    }
}
