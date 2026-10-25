package com.rcmclaim.edi837;

import com.rcmclaim.common.claim.Address;
import com.rcmclaim.common.claim.BillingProvider;
import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.common.claim.ClaimType;
import com.rcmclaim.common.claim.Diagnosis;
import com.rcmclaim.common.claim.Institutional;
import com.rcmclaim.common.claim.Patient;
import com.rcmclaim.common.claim.Payer;
import com.rcmclaim.common.claim.Receiver;
import com.rcmclaim.common.claim.RenderingProvider;
import com.rcmclaim.common.claim.ServiceLine;
import com.rcmclaim.common.claim.Submitter;
import com.rcmclaim.common.claim.Subscriber;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ClaimFixtures {

    private ClaimFixtures() {
    }

    public static ClaimMessage professional() {
        return new ClaimMessage(
                "CLM-2026-000123", 1, ClaimType.PROFESSIONAL, "1", null, "CH1",
                new Submitter("ACME BILLING", "SUB12345", "EDI DESK", "8005551234"),
                new Receiver("CLEARINGHOUSE1", "CH1RECEIVER"),
                new BillingProvider("GENERAL HOSPITAL TEST", "1234567893", "123456789", "207Q00000X",
                        new Address("100 MAIN ST", null, "SPRINGFIELD", "IL", "627010001")),
                new RenderingProvider("REYES", "ELENA", "1000000001", "207R00000X"),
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

    /** Same subscriber, but the patient is the subscriber's child -- exercises the 2000C loop. */
    public static ClaimMessage professionalWithDistinctPatient() {
        ClaimMessage base = professional();
        return new ClaimMessage(
                "CLM-2026-000124", 1, base.claimType(), base.frequencyCode(), base.originalClaimNumber(),
                base.clearinghouse(), base.submitter(), base.receiver(), base.billingProvider(), base.renderingProvider(),
                base.referringProvider(), base.serviceFacility(), base.payToProvider(),
                new Subscriber(base.subscriber().memberId(), base.subscriber().groupNumber(), "01",
                        base.subscriber().lastName(), base.subscriber().firstName(), base.subscriber().dob(),
                        base.subscriber().gender(), base.subscriber().address()),
                new Patient("MOORE", "ALEX", LocalDate.of(2015, 6, 1), "M", "19", base.subscriber().address()),
                base.payer(), base.claimFilingIndicator(), "ACC500003", base.totalCharge(), base.placeOfService(),
                base.serviceDateFrom(), base.serviceDateTo(), base.priorAuthNumber(), base.institutional(),
                base.diagnoses(), base.serviceLines(), base.otherPayers());
    }

    public static ClaimMessage institutional() {
        return new ClaimMessage(
                "CLM-2026-000456", 1, ClaimType.INSTITUTIONAL, "1", null, "CH1",
                new Submitter("ACME BILLING", "SUB12345", "EDI DESK", "8005551234"),
                new Receiver("CLEARINGHOUSE1", "CH1RECEIVER"),
                new BillingProvider("GENERAL HOSPITAL TEST", "1234567893", "123456789", "282N00000X",
                        new Address("100 MAIN ST", null, "SPRINGFIELD", "IL", "627010001")),
                null, null, null, null,
                new Subscriber("003582813204", "GRP11505", "18", "MOORE", "KEVIN",
                        LocalDate.of(1953, 12, 20), "M",
                        new Address("9947 SUNSET AVE", null, "GREENVILLE", "SC", "29681")),
                null,
                new Payer("MEDICARE PART A", "00004", new Address("PO BOX 4004", null, "BALTIMORE", "MD", "21244")),
                "MA", "ACC500002", new BigDecimal("9875.00"), "21",
                LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 5), "AUTH99812",
                new Institutional("111", LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 5), "1", "7", "01"),
                List.of(new Diagnosis("I2111", 1), new Diagnosis("E785", 2), new Diagnosis("I10", 3)),
                List.of(new ServiceLine(1, null, List.of(), "0120", new BigDecimal("6000.00"), new BigDecimal("4"),
                                "UN", LocalDate.of(2026, 3, 1), List.of(1), null),
                        new ServiceLine(2, null, List.of(), "0250", new BigDecimal("1875.00"), BigDecimal.ONE,
                                "UN", LocalDate.of(2026, 3, 1), List.of(1, 2), null),
                        new ServiceLine(3, "93010", List.of(), "0730", new BigDecimal("2000.00"), BigDecimal.ONE,
                                "UN", LocalDate.of(2026, 3, 2), List.of(1, 3), null)),
                List.of()
        );
    }
}
