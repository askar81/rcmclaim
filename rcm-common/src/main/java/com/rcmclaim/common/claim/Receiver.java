package com.rcmclaim.common.claim;

import jakarta.validation.constraints.NotBlank;

public record Receiver(
        @NotBlank String name,
        @NotBlank String id
) {
}
