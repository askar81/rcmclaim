package com.rcmclaim.common.claim;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record Payer(
        @NotBlank String name,
        @NotBlank String payerId,
        @NotNull @Valid Address address
) {
}
