package com.rcmclaim.common.claim;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Coordination-of-benefits payer, used to build loops 2320/2330A/2330B.
 * Field set is a provisional assumption (not specified in the original contract) —
 * confirm against the real COB requirements before relying on it in production.
 */
public record OtherPayer(
        @NotBlank String sequence,
        @NotBlank String name,
        @NotBlank String payerId,
        @NotBlank String claimFilingIndicator,
        @Valid Address address,
        @NotNull BigDecimal paidAmount
) {
}
