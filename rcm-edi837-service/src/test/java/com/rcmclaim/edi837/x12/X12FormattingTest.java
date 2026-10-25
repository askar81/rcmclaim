package com.rcmclaim.edi837.x12;

import com.rcmclaim.common.x12.X12Delimiters;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class X12FormattingTest {

    @Test
    void formatsDateAsCcyymmdd() {
        assertThat(X12Formatting.date8(LocalDate.of(2026, 2, 17))).isEqualTo("20260217");
    }

    @Test
    void formatsIsaDateAsYymmdd() {
        assertThat(X12Formatting.isaDate(LocalDate.of(2026, 2, 17))).isEqualTo("260217");
    }

    @Test
    void formatsIsaTimeAsHhmm() {
        assertThat(X12Formatting.isaTime(LocalDateTime.of(2026, 2, 17, 8, 5))).isEqualTo("0805");
    }

    @Test
    void stripsTrailingZerosFromAmounts() {
        assertThat(X12Formatting.amount(new BigDecimal("210.00"))).isEqualTo("210");
        assertThat(X12Formatting.amount(new BigDecimal("75.50"))).isEqualTo("75.5");
        assertThat(X12Formatting.amount(new BigDecimal("0.00"))).isEqualTo("0");
        assertThat(X12Formatting.amount(new BigDecimal("1234.00"))).isEqualTo("1234");
    }

    @Test
    void removesDecimalPointFromIcd10Codes() {
        assertThat(X12Formatting.icd10("N18.3")).isEqualTo("N183");
        assertThat(X12Formatting.icd10("e11.22")).isEqualTo("E1122");
    }

    @Test
    void zeroPadsToFixedWidth() {
        assertThat(X12Formatting.zeroPad(42, 9)).isEqualTo("000000042");
    }

    @Test
    void padsRightToFixedWidthAndTruncatesOverflow() {
        assertThat(X12Formatting.padRight("AB", 5)).isEqualTo("AB   ");
        assertThat(X12Formatting.padRight("ABCDEFGH", 5)).isEqualTo("ABCDE");
    }

    @Test
    void sanitizesTextByUppercasingAndStrippingDelimiters() {
        X12Delimiters delimiters = X12Delimiters.DEFAULT;
        assertThat(X12Formatting.text("spring*st:a^b~c", delimiters)).isEqualTo("SPRING ST A B C");
    }
}
