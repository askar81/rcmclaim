package com.rcmclaim.edi837.response.domain;

public enum ResponseFileStatus {
    /** Read from the inbound folder and saved, but not yet parsed into staging tables. */
    PENDING,
    /** Parsed successfully; rows exist in the type-specific staging table. */
    STAGED,
    /** Parsing failed; eligible for retry up to the configured attempt limit. */
    FAILED
}
