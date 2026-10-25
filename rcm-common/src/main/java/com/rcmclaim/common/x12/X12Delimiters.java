package com.rcmclaim.common.x12;

/**
 * Delimiters used to serialize an X12 interchange. Defaults match the values most
 * clearinghouses expect; override per clearinghouse via configuration.
 */
public record X12Delimiters(
        char element,
        char component,
        char repetition,
        char segmentTerminator
) {
    public static final X12Delimiters DEFAULT = new X12Delimiters('*', ':', '^', '~');
}
