package com.rcmclaim.common.claim;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

public record PayToProvider(
        @NotBlank String organizationName,
        String npi,
        @Valid Address address
) {
}
