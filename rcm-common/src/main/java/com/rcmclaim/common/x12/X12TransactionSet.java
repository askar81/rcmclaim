package com.rcmclaim.common.x12;

import com.rcmclaim.common.claim.ClaimType;

/** Implementation guide identifiers for the 837 transaction set variants this system produces. */
public enum X12TransactionSet {
    PROFESSIONAL_837P(ClaimType.PROFESSIONAL, "837", "005010X222A1", "837P"),
    INSTITUTIONAL_837I(ClaimType.INSTITUTIONAL, "837", "005010X223A2", "837I");

    /** GS01 / functional identifier code, same for both variants. */
    public static final String FUNCTIONAL_IDENTIFIER_CODE = "HC";

    private final ClaimType claimType;
    private final String transactionSetIdentifierCode;
    private final String implementationGuideVersion;
    private final String filePrefix;

    X12TransactionSet(ClaimType claimType, String transactionSetIdentifierCode,
                       String implementationGuideVersion, String filePrefix) {
        this.claimType = claimType;
        this.transactionSetIdentifierCode = transactionSetIdentifierCode;
        this.implementationGuideVersion = implementationGuideVersion;
        this.filePrefix = filePrefix;
    }

    public static X12TransactionSet forClaimType(ClaimType claimType) {
        return claimType == ClaimType.PROFESSIONAL ? PROFESSIONAL_837P : INSTITUTIONAL_837I;
    }

    public ClaimType claimType() {
        return claimType;
    }

    public String transactionSetIdentifierCode() {
        return transactionSetIdentifierCode;
    }

    public String implementationGuideVersion() {
        return implementationGuideVersion;
    }

    public String filePrefix() {
        return filePrefix;
    }
}
