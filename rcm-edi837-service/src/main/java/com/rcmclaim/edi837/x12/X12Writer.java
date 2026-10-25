package com.rcmclaim.edi837.x12;

import com.rcmclaim.common.x12.X12Delimiters;

/**
 * Appends X12 segments to an in-memory buffer using a configured set of delimiters.
 * Each {@link #segment} call writes exactly one segment (elements joined by the
 * element delimiter, terminated by the segment terminator) and counts toward the
 * running segment count used for SE01.
 */
public class X12Writer {

    private final X12Delimiters delimiters;
    private final StringBuilder buffer = new StringBuilder();
    private int segmentCount = 0;

    public X12Writer(X12Delimiters delimiters) {
        this.delimiters = delimiters;
    }

    public X12Delimiters delimiters() {
        return delimiters;
    }

    /** Writes a segment from already-formatted elements (segment id first). Null elements become empty. */
    public X12Writer segment(String... elements) {
        StringBuilder line = new StringBuilder();
        for (int i = 0; i < elements.length; i++) {
            if (i > 0) {
                line.append(delimiters.element());
            }
            line.append(elements[i] == null ? "" : elements[i]);
        }
        line.append(delimiters.segmentTerminator());
        buffer.append(line);
        segmentCount++;
        return this;
    }

    /** Joins sub-elements with the component delimiter to form a single composite element. */
    public String composite(String... subElements) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < subElements.length; i++) {
            if (i > 0) {
                sb.append(delimiters.component());
            }
            sb.append(subElements[i] == null ? "" : subElements[i]);
        }
        return sb.toString();
    }

    public int segmentCount() {
        return segmentCount;
    }

    public String toX12String() {
        return buffer.toString();
    }
}
