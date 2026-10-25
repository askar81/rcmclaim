package com.rcmclaim.common.claim;

import jakarta.validation.constraints.NotBlank;

public record RenderingProvider(
        @NotBlank String lastName,
        @NotBlank String firstName,
        @NotBlank String npi,
        String taxonomyCode
) {
}
