package com.rcmclaim.edi837.response.x12;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Parses a raw X12 interchange into segments, detecting delimiters from the ISA segment
 * itself rather than trusting our own outbound configuration -- a clearinghouse's reply
 * is a separate file we don't control the formatting of, even if in practice it usually
 * matches what we sent it. Assumes the standard fixed-width 106-byte ISA segment with
 * single-character delimiters, which is near-universal in production X12.
 */
public final class X12Reader {

    private static final int ISA_FIXED_LENGTH = 106;
    private static final int ELEMENT_SEPARATOR_INDEX = 3;
    private static final int COMPONENT_SEPARATOR_INDEX = 104;
    private static final int SEGMENT_TERMINATOR_INDEX = 105;

    private X12Reader() {
    }

    public static X12Document read(String rawContent) {
        if (rawContent == null || rawContent.length() < ISA_FIXED_LENGTH || !rawContent.startsWith("ISA")) {
            throw new IllegalArgumentException("Content does not start with a valid fixed-width ISA segment");
        }

        char elementSeparator = rawContent.charAt(ELEMENT_SEPARATOR_INDEX);
        char componentSeparator = rawContent.charAt(COMPONENT_SEPARATOR_INDEX);
        char segmentTerminator = rawContent.charAt(SEGMENT_TERMINATOR_INDEX);

        List<X12Segment> segments = new ArrayList<>();
        Pattern segmentSplitter = Pattern.compile(Pattern.quote(String.valueOf(segmentTerminator)));
        Pattern elementSplitter = Pattern.compile(Pattern.quote(String.valueOf(elementSeparator)));

        for (String rawSegment : segmentSplitter.split(rawContent)) {
            String trimmed = rawSegment.strip();
            if (trimmed.isEmpty()) {
                continue;
            }
            String[] parts = elementSplitter.split(trimmed);
            if (parts.length == 0) {
                continue;
            }
            segments.add(new X12Segment(parts[0], Arrays.asList(parts).subList(1, parts.length)));
        }

        return new X12Document(elementSeparator, componentSeparator, segmentTerminator, segments);
    }
}
