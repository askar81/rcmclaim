package com.rcmclaim.intake.validation;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NpiValidatorTest {

    @Test
    void acceptsKnownValidNpi() {
        assertThat(NpiValidator.isValid("1234567893")).isTrue();
    }

    @Test
    void rejectsWrongCheckDigit() {
        assertThat(NpiValidator.isValid("1234567890")).isFalse();
    }

    @Test
    void rejectsWrongLength() {
        assertThat(NpiValidator.isValid("12345")).isFalse();
    }

    @Test
    void rejectsNonNumeric() {
        assertThat(NpiValidator.isValid("12345ABC93")).isFalse();
    }

    @Test
    void rejectsNull() {
        assertThat(NpiValidator.isValid(null)).isFalse();
    }
}
