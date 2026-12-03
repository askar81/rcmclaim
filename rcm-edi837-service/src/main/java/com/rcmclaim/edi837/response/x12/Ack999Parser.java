package com.rcmclaim.edi837.response.x12;

import com.rcmclaim.edi837.response.domain.Staged999Entity;

import java.util.ArrayList;
import java.util.List;

/**
 * Extracts one {@link Staged999Entity} per AK2/AK5 pair (one acknowledged transaction
 * set) from a 999 functional acknowledgment. Stages AK5's own error codes (AK502-AK506)
 * rather than tracking the more granular segment/element-level AK3/AK4 notes -- enough
 * detail to know what kind of error occurred without a full AK3/AK4 state machine.
 */
public final class Ack999Parser {

    private Ack999Parser() {
    }

    public static List<Staged999Entity> parse(X12Document document, long responseFileId) {
        List<Staged999Entity> results = new ArrayList<>();
        String groupControlNumber = null;
        String groupAckCode = null;

        String pendingTransactionSetIdCode = null;
        String pendingTransactionSetControlNumber = null;

        for (X12Segment segment : document.segments()) {
            switch (segment.id()) {
                case "AK1" -> groupControlNumber = segment.element(1);
                case "AK2" -> {
                    pendingTransactionSetIdCode = segment.element(0);
                    pendingTransactionSetControlNumber = segment.element(1);
                }
                case "AK5" -> {
                    String ackCode = segment.element(0);
                    String errorCodes = String.join(",", segment.elements().subList(
                            1, segment.elements().size()).stream().filter(s -> s != null && !s.isBlank()).toList());
                    results.add(new Staged999Entity(responseFileId, groupControlNumber,
                            pendingTransactionSetIdCode, pendingTransactionSetControlNumber,
                            ackCode, null, errorCodes.isBlank() ? null : errorCodes));
                }
                case "AK9" -> groupAckCode = segment.element(0);
                default -> { /* not relevant to staging */ }
            }
        }

        for (Staged999Entity entity : results) {
            entity.setGroupAckCode(groupAckCode);
        }
        return results;
    }
}
