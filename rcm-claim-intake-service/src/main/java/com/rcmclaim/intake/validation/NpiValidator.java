package com.rcmclaim.intake.validation;

/**
 * Validates an NPI's check digit per the CMS algorithm: prepend the constant prefix
 * "80840" to the NPI's first 9 digits and run the standard Luhn check digit
 * calculation over the resulting 14 digits; the result must equal the NPI's 10th digit.
 */
public final class NpiValidator {

    private static final String PREFIX = "80840";

    private NpiValidator() {
    }

    public static boolean isValid(String npi) {
        if (npi == null || !npi.matches("\\d{10}")) {
            return false;
        }
        String base = PREFIX + npi.substring(0, 9);
        int expectedCheckDigit = luhnCheckDigit(base);
        int actualCheckDigit = npi.charAt(9) - '0';
        return expectedCheckDigit == actualCheckDigit;
    }

    private static int luhnCheckDigit(String digits) {
        int sum = 0;
        boolean doubleDigit = true;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (doubleDigit) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            sum += d;
            doubleDigit = !doubleDigit;
        }
        int mod = sum % 10;
        return mod == 0 ? 0 : 10 - mod;
    }
}
