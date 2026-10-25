package com.rcmclaim.common.claim;

import jakarta.validation.constraints.NotBlank;

public record ReferringProvider(
        @NotBlank String lastName,
        @NotBlank String firstName,
        @NotBlank String npi
) {
}
