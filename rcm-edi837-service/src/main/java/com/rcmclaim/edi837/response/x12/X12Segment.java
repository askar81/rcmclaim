package com.rcmclaim.edi837.response.x12;

import java.util.List;

/** One parsed X12 segment: its id (SE01 position 0) and raw elements (not sub-split into components). */
public record X12Segment(String id, List<String> elements) {

    public String element(int index) {
        return index < elements.size() ? elements.get(index) : null;
    }
}
