package com.rcmclaim.edi837.x12.builder;

import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.common.claim.Diagnosis;
import com.rcmclaim.common.claim.ServiceLine;
import com.rcmclaim.edi837.config.ClearinghouseSettings;
import com.rcmclaim.edi837.x12.X12Formatting;
import com.rcmclaim.edi837.x12.X12Writer;

import java.util.List;

/** Loop 2300/2400 for 837P (005010X222A1): ABK/ABF diagnosis qualifiers, SV1 service lines. */
public class Professional837Builder extends AbstractEdi837Builder {

    public Professional837Builder(X12Writer writer, ClearinghouseSettings settings) {
        super(writer, settings);
    }

    @Override
    protected void writeClaimLoop(ClaimMessage claim) {
        writer.segment("CLM", claim.patientControlNumber(), X12Formatting.amount(claim.totalCharge()), "", "",
                writer.composite(claim.placeOfService(), "B", claim.frequencyCode()),
                "Y", "A", "Y", "Y");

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
            String qualifier = i == 0 ? "ABK" : "ABF";
            elements[i + 1] = writer.composite(qualifier, X12Formatting.icd10(diagnoses.get(i).code()));
        }
        writer.segment(elements);
    }

    @Override
    protected void writeServiceLines(ClaimMessage claim) {
        for (ServiceLine line : claim.serviceLines()) {
            writer.segment("LX", String.valueOf(line.lineNumber()));

            List<String> procedureParts = new java.util.ArrayList<>();
            procedureParts.add("HC");
            procedureParts.add(line.cptCode());
            if (line.modifiers() != null) {
                procedureParts.addAll(line.modifiers());
            }

            String pointers = line.diagnosisPointers().stream()
                    .map(String::valueOf)
                    .reduce((a, b) -> a + writer.delimiters().component() + b)
                    .orElse("");

            writer.segment("SV1", writer.composite(procedureParts.toArray(new String[0])),
                    X12Formatting.amount(line.chargeAmount()), line.unitType(),
                    X12Formatting.amount(line.units()), "", "", pointers);

            writer.segment("DTP", "472", "D8", X12Formatting.date8(line.serviceDate()));

            if (line.ndc() != null) {
                writer.segment("LIN", "", "N4", line.ndc());
            }
        }
    }
}
