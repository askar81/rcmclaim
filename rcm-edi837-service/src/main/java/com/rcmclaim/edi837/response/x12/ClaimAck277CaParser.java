package com.rcmclaim.edi837.response.x12;

import com.rcmclaim.edi837.response.domain.Staged277CaEntity;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Extracts one {@link Staged277CaEntity} per STC (claim status) segment from a 277CA
 * claim acknowledgment. 277CA's full loop hierarchy (2000A-2200D) is not modeled;
 * instead this does a sequential scan that tracks the patient control number from the
 * nearest preceding REF segment carrying one of the qualifiers clearinghouses commonly
 * use for it (1K, EJ, D9), and pairs it with the next STC it sees. Good enough for
 * staging; a file with claims interleaved in an unusual order could mis-pair -- flag
 * if that turns out to matter in practice.
 */
public final class ClaimAck277CaParser {

    private static final Set<String> PATIENT_CONTROL_NUMBER_QUALIFIERS = Set.of("1K", "EJ", "D9");

    private ClaimAck277CaParser() {
    }

    public static List<Staged277CaEntity> parse(X12Document document, long responseFileId) {
        List<Staged277CaEntity> results = new ArrayList<>();
        String currentPatientControlNumber = null;

        for (X12Segment segment : document.segments()) {
            switch (segment.id()) {
                case "REF" -> {
                    String qualifier = segment.element(0);
                    if (qualifier != null && PATIENT_CONTROL_NUMBER_QUALIFIERS.contains(qualifier)) {
                        currentPatientControlNumber = segment.element(1);
                    }
                }
                case "STC" -> {
                    List<String> statusComponents = document.splitComponents(segment.element(0));
                    String categoryCode = statusComponents.size() > 0 ? statusComponents.get(0) : null;
                    String statusCode = statusComponents.size() > 1 ? statusComponents.get(1) : null;
                    String entityCode = statusComponents.size() > 2 ? statusComponents.get(2) : null;
                    String statusDate = segment.element(1);
                    BigDecimal totalCharge = parseAmount(segment.element(3));

                    results.add(new Staged277CaEntity(responseFileId, currentPatientControlNumber,
                            categoryCode, statusCode, entityCode, statusDate, totalCharge));
                }
                default -> { /* not relevant to staging */ }
            }
        }
        return results;
    }

    private static BigDecimal parseAmount(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
