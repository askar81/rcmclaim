package com.rcmclaim.edi837.response.x12;

import com.rcmclaim.edi837.response.domain.TransactionSetType;

public final class TransactionSetDetector {

    private TransactionSetDetector() {
    }

    public static TransactionSetType detect(X12Document document) {
        return document.segments().stream()
                .filter(s -> "ST".equals(s.id()))
                .findFirst()
                .map(s -> TransactionSetType.fromSt01(s.element(0)))
                .orElse(TransactionSetType.UNKNOWN);
    }
}
