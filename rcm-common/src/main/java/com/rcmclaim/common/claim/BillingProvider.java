package com.rcmclaim.common.claim;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record BillingProvider(
        @NotBlank String organizationName,
        @NotBlank String npi,
        @NotBlank String taxId,
        String taxonomyCode,
        @NotNull @Valid Address address
) {
}
