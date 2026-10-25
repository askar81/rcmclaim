package com.rcmclaim.common.claim;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ServiceLine(
        @NotNull @Positive Integer lineNumber,
        String cptCode,
        List<String> modifiers,
        String revenueCode,
        @NotNull @Positive BigDecimal chargeAmount,
        @NotNull @Positive BigDecimal units,
        @NotBlank String unitType,
        @NotNull LocalDate serviceDate,
        @NotEmpty List<Integer> diagnosisPointers,
        String ndc
) {
}
