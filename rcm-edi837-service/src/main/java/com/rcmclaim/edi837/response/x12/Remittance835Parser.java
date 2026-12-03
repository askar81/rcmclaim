package com.rcmclaim.edi837.response.x12;

import com.rcmclaim.edi837.response.domain.Staged835Entity;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Extracts one {@link Staged835Entity} per CLP (claim payment) segment from an 835
 * remittance advice. CLP is self-contained (it directly carries the patient control
 * number in CLP01), so unlike 277CA this needs no cross-segment state tracking.
 */
public final class Remittance835Parser {

    private Remittance835Parser() {
    }

    public static List<Staged835Entity> parse(X12Document document, long responseFileId) {
        List<Staged835Entity> results = new ArrayList<>();

        for (X12Segment segment : document.segments()) {
            if (!"CLP".equals(segment.id())) {
                continue;
            }
            results.add(new Staged835Entity(
                    responseFileId,
                    segment.element(0),
                    segment.element(1),
                    parseAmount(segment.element(2)),
                    parseAmount(segment.element(3)),
                    parseAmount(segment.element(4)),
                    segment.element(6)));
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
