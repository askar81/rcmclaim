package com.rcmclaim.edi837.x12.builder;

import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.common.claim.Diagnosis;
import com.rcmclaim.common.claim.Institutional;
import com.rcmclaim.common.claim.ServiceLine;
import com.rcmclaim.edi837.config.ClearinghouseSettings;
import com.rcmclaim.edi837.x12.X12Formatting;
import com.rcmclaim.edi837.x12.X12Writer;

import java.util.List;

/** Loop 2300/2400 for 837I (005010X223A2): BK/BF diagnosis qualifiers, CL1, DTP*434/435, SV2 service lines. */
public class Institutional837Builder extends AbstractEdi837Builder {

    public Institutional837Builder(X12Writer writer, ClearinghouseSettings settings) {
        super(writer, settings);
    }

    @Override
    protected void writeClaimLoop(ClaimMessage claim) {
        writer.segment("CLM", claim.patientControlNumber(), X12Formatting.amount(claim.totalCharge()), "", "",
                writer.composite(claim.placeOfService(), "B", claim.frequencyCode()),
                "Y", "A", "Y", "Y");

        Institutional institutional = claim.institutional();
        writer.segment("CL1", institutional.admissionType(), institutional.admissionSource(), institutional.patientStatus());

        if (institutional.admissionDate() != null) {
            writer.segment("DTP", "435", "D8", X12Formatting.date8(institutional.admissionDate()));
        }
        writer.segment("DTP", "434", "RD8",
                X12Formatting.date8(claim.serviceDateFrom()) + "-" + X12Formatting.date8(claim.serviceDateTo()));

        if (claim.priorAuthNumber() != null) {
            writer.segment("REF", "G1", claim.priorAuthNumber());
        }
        if (claim.originalClaimNumber() != null) {
            writer.segment("REF", "F8", claim.originalClaimNumber());
        }

        writeDiagnoses(claim.diagnoses());
    }

    private void writeDiagnoses(List<Diagnosis> diagnoses) {
        String[] elements = new String[diagnoses.size() + 1];
        elements[0] = "HI";
        for (int i = 0; i < diagnoses.size(); i++) {
            String qualifier = i == 0 ? "BK" : "BF";
            elements[i + 1] = writer.composite(qualifier, X12Formatting.icd10(diagnoses.get(i).code()));
        }
        writer.segment(elements);
    }

    @Override
    protected void writeServiceLines(ClaimMessage claim) {
        for (ServiceLine line : claim.serviceLines()) {
            writer.segment("LX", String.valueOf(line.lineNumber()));

            String procedureComposite = line.cptCode() != null ? writer.composite("HC", line.cptCode()) : "";

            writer.segment("SV2", line.revenueCode(), procedureComposite,
                    X12Formatting.amount(line.chargeAmount()), line.unitType(), X12Formatting.amount(line.units()));

            writer.segment("DTP", "472", "D8", X12Formatting.date8(line.serviceDate()));

            if (line.ndc() != null) {
                writer.segment("LIN", "", "N4", line.ndc());
            }
        }
    }
}
