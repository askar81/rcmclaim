package com.rcmclaim.edi837.x12.builder;

import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.common.claim.ClaimType;
import com.rcmclaim.common.x12.X12TransactionSet;
import com.rcmclaim.edi837.config.ClearinghouseSettings;
import com.rcmclaim.edi837.x12.X12Writer;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Assembles one complete X12 interchange (ISA..IEA) for a group of same-claim-type,
 * same-clearinghouse claims, chunking into multiple ST/SE transaction sets when the
 * group exceeds {@code maxClaimsPerSt}.
 */
public final class Edi837FileBuilder {

    private Edi837FileBuilder() {
    }

    public static String build(List<ClaimMessage> claims, ClearinghouseSettings settings,
                                String isa13, String gs06, List<String> st02PerChunk,
                                int maxClaimsPerSt, LocalDateTime now, String batchId) {
        if (claims.isEmpty()) {
            throw new IllegalArgumentException("Cannot build an 837 file from an empty claim list");
        }
        ClaimType claimType = claims.get(0).claimType();
        X12TransactionSet txSet = X12TransactionSet.forClaimType(claimType);
        X12Writer writer = new X12Writer(settings.toDelimiters());
        AbstractEdi837Builder builder = claimType == ClaimType.PROFESSIONAL
                ? new Professional837Builder(writer, settings)
                : new Institutional837Builder(writer, settings);

        ClaimMessage first = claims.get(0);
        String senderId = first.submitter().id();
        String receiverId = first.receiver().id();

        builder.writeInterchangeEnvelopeStart(isa13, now, senderId, receiverId);
        builder.writeFunctionalGroupStart(gs06, now, txSet, senderId, receiverId);

        List<List<ClaimMessage>> chunks = chunk(claims, maxClaimsPerSt);
        if (chunks.size() != st02PerChunk.size()) {
            throw new IllegalArgumentException("Expected " + chunks.size() + " ST control numbers, got " + st02PerChunk.size());
        }
        for (int i = 0; i < chunks.size(); i++) {
            builder.writeTransactionSet(st02PerChunk.get(i), batchId, now, chunks.get(i), txSet);
        }

        builder.writeFunctionalGroupEnd(gs06, chunks.size());
        builder.writeInterchangeEnvelopeEnd(isa13);

        return writer.toX12String();
    }

    public static int chunkCount(int claimCount, int maxClaimsPerSt) {
        return (int) Math.ceil(claimCount / (double) maxClaimsPerSt);
    }

    private static List<List<ClaimMessage>> chunk(List<ClaimMessage> claims, int maxClaimsPerSt) {
        List<List<ClaimMessage>> chunks = new ArrayList<>();
        for (int i = 0; i < claims.size(); i += maxClaimsPerSt) {
            chunks.add(claims.subList(i, Math.min(i + maxClaimsPerSt, claims.size())));
        }
        return chunks;
    }
}
