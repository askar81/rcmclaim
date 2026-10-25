package com.rcmclaim.common.claim;

import jakarta.validation.constraints.NotBlank;

public record Submitter(
        @NotBlank String name,
        @NotBlank String id,
        String contactName,
        String phone
) {
}
