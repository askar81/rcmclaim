package com.rcmclaim.edi837.x12;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Normalization rules shared by every loop builder: dates, amounts, text and codes. */
public final class X12Formatting {

    private static final DateTimeFormatter CCYYMMDD = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter YYMMDD = DateTimeFormatter.ofPattern("yyMMdd");
    private static final DateTimeFormatter HHMM = DateTimeFormatter.ofPattern("HHmm");

    private X12Formatting() {
    }

    public static String date8(LocalDate date) {
        return date == null ? null : date.format(CCYYMMDD);
    }

    public static String isaDate(LocalDate date) {
        return date.format(YYMMDD);
    }

    public static String isaTime(LocalDateTime dateTime) {
        return dateTime.format(HHMM);
    }

    /** Strips trailing zeros so "210.00" becomes "210" and "75.50" becomes "75.5". */
    public static String amount(BigDecimal amount) {
        if (amount == null) {
            return null;
        }
        BigDecimal stripped = amount.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.setScale(0).toPlainString() : stripped.toPlainString();
    }

    /** Uppercases free text and removes characters that would conflict with the active delimiters. */
    public static String text(String value, com.rcmclaim.common.x12.X12Delimiters delimiters) {
        if (value == null) {
            return null;
        }
        String upper = value.toUpperCase();
        StringBuilder sb = new StringBuilder(upper.length());
        for (char c : upper.toCharArray()) {
            if (c == delimiters.element() || c == delimiters.component()
                    || c == delimiters.repetition() || c == delimiters.segmentTerminator()) {
                sb.append(' ');
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Removes the decimal point from an ICD-10 code, e.g. "N18.3" -> "N183". */
    public static String icd10(String code) {
        return code == null ? null : code.replace(".", "").toUpperCase();
    }

    public static String zeroPad(long value, int width) {
        return String.format("%0" + width + "d", value);
    }

    public static String padRight(String value, int width) {
        String v = value == null ? "" : value;
        if (v.length() >= width) {
            return v.substring(0, width);
        }
        StringBuilder sb = new StringBuilder(v);
        while (sb.length() < width) {
            sb.append(' ');
        }
        return sb.toString();
    }
}
