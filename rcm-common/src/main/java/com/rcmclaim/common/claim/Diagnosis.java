package com.rcmclaim.common.claim;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record Diagnosis(
        @NotBlank String code,
        @NotNull @Positive Integer pointer
) {
}
