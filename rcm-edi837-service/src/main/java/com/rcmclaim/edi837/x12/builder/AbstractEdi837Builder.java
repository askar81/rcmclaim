package com.rcmclaim.edi837.x12.builder;

import com.rcmclaim.common.claim.Address;
import com.rcmclaim.common.claim.BillingProvider;
import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.common.claim.OtherPayer;
import com.rcmclaim.common.claim.PayToProvider;
import com.rcmclaim.common.claim.Payer;
import com.rcmclaim.common.claim.Receiver;
import com.rcmclaim.common.claim.ReferringProvider;
import com.rcmclaim.common.claim.RenderingProvider;
import com.rcmclaim.common.claim.ServiceFacility;
import com.rcmclaim.common.claim.Subscriber;
import com.rcmclaim.common.claim.Submitter;
import com.rcmclaim.common.x12.X12TransactionSet;
import com.rcmclaim.edi837.config.ClearinghouseSettings;
import com.rcmclaim.edi837.x12.X12Formatting;
import com.rcmclaim.edi837.x12.X12Writer;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the loops common to both 837P and 837I: envelope, submitter/receiver,
 * billing provider / subscriber / patient hierarchy, referring/rendering/service-facility
 * providers, COB (other payers), and trailers. Subclasses supply the claim-type-specific
 * 2300 claim loop and 2400 service line loop.
 */
public abstract class AbstractEdi837Builder {

    protected final X12Writer writer;
    protected final ClearinghouseSettings settings;

    protected AbstractEdi837Builder(X12Writer writer, ClearinghouseSettings settings) {
        this.writer = writer;
        this.settings = settings;
    }

    public X12Writer writer() {
        return writer;
    }

    public void writeInterchangeEnvelopeStart(String isa13, LocalDateTime now, String senderId, String receiverId) {
        writer.segment("ISA",
                "00", X12Formatting.padRight("", 10),
                "00", X12Formatting.padRight("", 10),
                settings.getIsaSenderQualifier(), X12Formatting.padRight(senderId, 15),
                settings.getIsaReceiverQualifier(), X12Formatting.padRight(receiverId, 15),
                X12Formatting.isaDate(now.toLocalDate()), X12Formatting.isaTime(now),
                String.valueOf(writer.delimiters().repetition()),
                "00501", isa13, "0", settings.getUsageIndicator(),
                String.valueOf(writer.delimiters().component()));
    }

    public void writeFunctionalGroupStart(String gs06, LocalDateTime now, X12TransactionSet txSet,
                                           String senderId, String receiverId) {
        writer.segment("GS", X12TransactionSet.FUNCTIONAL_IDENTIFIER_CODE,
                senderId, receiverId,
                X12Formatting.date8(now.toLocalDate()), X12Formatting.isaTime(now),
                gs06, "X", txSet.implementationGuideVersion());
    }

    public void writeFunctionalGroupEnd(String gs06, int transactionSetCount) {
        writer.segment("GE", String.valueOf(transactionSetCount), gs06);
    }

    public void writeInterchangeEnvelopeEnd(String isa13) {
        writer.segment("IEA", "1", isa13);
    }

    /** Writes one ST..SE transaction set containing the given claims, returns nothing (segment count is self-tracked). */
    public void writeTransactionSet(String st02, String batchId, LocalDateTime now,
                                     List<ClaimMessage> claims, X12TransactionSet txSet) {
        int countBeforeSt = writer.segmentCount();
        writer.segment("ST", txSet.transactionSetIdentifierCode(), st02, txSet.implementationGuideVersion());
        writer.segment("BHT", "0019", "00", batchId, X12Formatting.date8(now.toLocalDate()),
                X12Formatting.isaTime(now), "CH");

        ClaimMessage first = claims.get(0);
        writeSubmitter(first.submitter());
        writeReceiver(first.receiver());

        int hlCounter = writeClaimHierarchy(claims);

        int segmentsSoFar = writer.segmentCount() - countBeforeSt;
        writer.segment("SE", String.valueOf(segmentsSoFar + 1), st02);
    }

    private void writeSubmitter(Submitter submitter) {
        writer.segment("NM1", "41", "2", text(submitter.name()), "", "", "", "", "46", submitter.id());
        if (submitter.contactName() != null) {
            writer.segment("PER", "IC", text(submitter.contactName()), "TE", submitter.phone());
        }
    }

    private void writeReceiver(Receiver receiver) {
        writer.segment("NM1", "40", "2", text(receiver.name()), "", "", "", "", "46", receiver.id());
    }

    private int writeClaimHierarchy(List<ClaimMessage> claims) {
        int[] hlCounter = {1};

        Map<String, List<ClaimMessage>> byBillingProvider = groupPreservingOrder(claims,
                c -> c.billingProvider().npi());

        for (List<ClaimMessage> billingGroupClaims : byBillingProvider.values()) {
            int billingHlId = hlCounter[0]++;
            writeBillingProviderLoop(billingHlId, billingGroupClaims.get(0).billingProvider(), billingGroupClaims.get(0).payToProvider());

            Map<String, List<ClaimMessage>> bySubscriber = groupPreservingOrder(billingGroupClaims,
                    c -> c.subscriber().memberId());

            for (List<ClaimMessage> subscriberClaims : bySubscriber.values()) {
                int subscriberHlId = hlCounter[0]++;
                boolean hasDistinctPatientClaim = subscriberClaims.stream().anyMatch(ClaimMessage::hasDistinctPatient);
                writeSubscriberLoop(subscriberHlId, billingHlId, subscriberClaims.get(0).subscriber(),
                        subscriberClaims.get(0).payer(), subscriberClaims.get(0).claimFilingIndicator(),
                        hasDistinctPatientClaim);

                for (ClaimMessage claim : subscriberClaims) {
                    if (claim.hasDistinctPatient()) {
                        int patientHlId = hlCounter[0]++;
                        writePatientLoop(patientHlId, subscriberHlId, claim.patient());
                        writeClaimAndServiceLines(claim);
                    } else {
                        writeClaimAndServiceLines(claim);
                    }
                }
            }
        }
        return hlCounter[0];
    }

    private <T> Map<T, List<ClaimMessage>> groupPreservingOrder(List<ClaimMessage> claims,
                                                                  java.util.function.Function<ClaimMessage, T> keyFn) {
        Map<T, List<ClaimMessage>> result = new LinkedHashMap<>();
        for (ClaimMessage claim : claims) {
            result.computeIfAbsent(keyFn.apply(claim), k -> new java.util.ArrayList<>()).add(claim);
        }
        return result;
    }

    private void writeBillingProviderLoop(int hlId, BillingProvider provider, PayToProvider payTo) {
        writer.segment("HL", String.valueOf(hlId), "", "20", "1");
        if (provider.taxonomyCode() != null) {
            writer.segment("PRV", "BI", "PXC", provider.taxonomyCode());
        }
        writer.segment("NM1", "85", "2", text(provider.organizationName()), "", "", "", "", "XX", provider.npi());
        writeAddress(provider.address());
        writer.segment("REF", "EI", provider.taxId());

        if (payTo != null) {
            writer.segment("NM1", "87", "2", text(payTo.organizationName()));
            if (payTo.address() != null) {
                writeAddress(payTo.address());
            }
        }
    }

    private void writeSubscriberLoop(int hlId, int parentHlId, Subscriber subscriber, Payer payer,
                                      String claimFilingIndicator, boolean hasPatientChild) {
        writer.segment("HL", String.valueOf(hlId), String.valueOf(parentHlId), "22", hasPatientChild ? "1" : "0");
        writer.segment("SBR", "P", subscriber.relationshipToPatient(), "", "", "", "", "", "", claimFilingIndicator);
        writer.segment("NM1", "IL", "1", text(subscriber.lastName()), text(subscriber.firstName()),
                "", "", "", "MI", subscriber.memberId());
        writeAddress(subscriber.address());
        writer.segment("DMG", "D8", X12Formatting.date8(subscriber.dob()), subscriber.gender());

        writer.segment("NM1", "PR", "2", text(payer.name()), "", "", "", "", "PI", payer.payerId());
        writeAddress(payer.address());
    }

    private void writePatientLoop(int hlId, int parentHlId, com.rcmclaim.common.claim.Patient patient) {
        writer.segment("HL", String.valueOf(hlId), String.valueOf(parentHlId), "23", "0");
        writer.segment("PAT", patient.relationshipToSubscriber());
        writer.segment("NM1", "QC", "1", text(patient.lastName()), text(patient.firstName()));
        writeAddress(patient.address());
        writer.segment("DMG", "D8", X12Formatting.date8(patient.dob()), patient.gender());
    }

    private void writeClaimAndServiceLines(ClaimMessage claim) {
        writeClaimLoop(claim);
        writeReferringRenderingServiceFacility(claim);
        writeOtherPayers(claim.otherPayers());
        writeServiceLines(claim);
    }

    private void writeReferringRenderingServiceFacility(ClaimMessage claim) {
        RenderingProvider rendering = claim.renderingProvider();
        if (rendering != null) {
            writer.segment("NM1", "82", "1", text(rendering.lastName()), text(rendering.firstName()),
                    "", "", "", "XX", rendering.npi());
        }
        ReferringProvider referring = claim.referringProvider();
        if (referring != null) {
            writer.segment("NM1", "DN", "1", text(referring.lastName()), text(referring.firstName()),
                    "", "", "", "XX", referring.npi());
        }
        ServiceFacility facility = claim.serviceFacility();
        if (facility != null) {
            writer.segment("NM1", "77", "2", text(facility.name()), "", "", "", "",
                    facility.npi() != null ? "XX" : "", facility.npi());
            if (facility.address() != null) {
                writeAddress(facility.address());
            }
        }
    }

    private void writeOtherPayers(List<OtherPayer> otherPayers) {
        if (otherPayers == null) {
            return;
        }
        for (OtherPayer otherPayer : otherPayers) {
            writer.segment("SBR", otherPayer.sequence(), "", "", "", "", "", "", "", otherPayer.claimFilingIndicator());
            writer.segment("AMT", "D", X12Formatting.amount(otherPayer.paidAmount()));
            writer.segment("NM1", "PR", "2", text(otherPayer.name()), "", "", "", "", "PI", otherPayer.payerId());
            if (otherPayer.address() != null) {
                writeAddress(otherPayer.address());
            }
        }
    }

    private void writeAddress(Address address) {
        writer.segment("N3", text(address.line1()), text(address.line2()));
        writer.segment("N4", text(address.city()), address.state(), address.zip());
    }

    protected String text(String value) {
        return X12Formatting.text(value, writer.delimiters());
    }

    protected abstract void writeClaimLoop(ClaimMessage claim);

    protected abstract void writeServiceLines(ClaimMessage claim);
}
