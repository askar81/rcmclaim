package com.rcmclaim.edi837.response.x12;

import java.util.List;

/** A parsed X12 interchange: its detected delimiters and the flat list of segments it contains. */
public record X12Document(char elementSeparator, char componentSeparator, char segmentTerminator,
                           List<X12Segment> segments) {

    public List<String> splitComponents(String element) {
        if (element == null) {
            return List.of();
        }
        return List.of(element.split(java.util.regex.Pattern.quote(String.valueOf(componentSeparator))));
    }
}
