package com.rcmclaim.edi837.response.domain;

/** The response transaction sets this pipeline knows how to stage. */
public enum TransactionSetType {
    ACK_999,
    CLAIM_ACK_277CA,
    REMITTANCE_835,
    UNKNOWN;

    public static TransactionSetType fromSt01(String st01) {
        if (st01 == null) {
            return UNKNOWN;
        }
        return switch (st01) {
            case "999" -> ACK_999;
            case "277" -> CLAIM_ACK_277CA;
            case "835" -> REMITTANCE_835;
            default -> UNKNOWN;
        };
    }
}
