package com.rcmclaim.common.x12;

/** ISA15 usage indicator. */
public enum UsageIndicator {
    PRODUCTION("P"),
    TEST("T");

    private final String code;

    UsageIndicator(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
