package com.rcmclaim.common.claim;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

public record ServiceFacility(
        @NotBlank String name,
        String npi,
        @Valid Address address
) {
}
