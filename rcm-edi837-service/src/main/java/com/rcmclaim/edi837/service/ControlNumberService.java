package com.rcmclaim.edi837.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * Generates ISA13/GS06/ST02 control numbers backed by a {@code SELECT ... FOR UPDATE}
 * row lock, so values never repeat across service instances or restarts.
 */
@Service
public class ControlNumberService {

    private final ControlNumberIncrementer incrementer;

    public ControlNumberService(ControlNumberIncrementer incrementer) {
        this.incrementer = incrementer;
    }

    public String nextIsa13(String clearinghouse) {
        return zeroPad9(next(clearinghouse, "ISA"));
    }

    public String nextGs06(String clearinghouse) {
        return zeroPad9(next(clearinghouse, "GS"));
    }

    public String nextSt02(String clearinghouse) {
        return zeroPad9(next(clearinghouse, "ST"));
    }

    private long next(String clearinghouse, String counterType) {
        String id = clearinghouse + "|" + counterType;
        try {
            return incrementer.increment(id, clearinghouse, counterType);
        } catch (DataIntegrityViolationException raceOnFirstInsert) {
            return incrementer.increment(id, clearinghouse, counterType);
        }
    }

    private static String zeroPad9(long value) {
        return com.rcmclaim.edi837.x12.X12Formatting.zeroPad(value, 9);
    }
}
