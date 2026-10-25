package com.rcmclaim.common.claim;

import jakarta.validation.constraints.NotBlank;

public record Address(
        @NotBlank String line1,
        String line2,
        @NotBlank String city,
        @NotBlank String state,
        @NotBlank String zip
) {
}
