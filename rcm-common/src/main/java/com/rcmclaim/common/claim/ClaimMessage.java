package com.rcmclaim.common.claim;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * The Kafka message contract for {@code rcm.claims.inbound}.
 */
public record ClaimMessage(
        @NotBlank String claimId,
        @NotNull @Positive Integer claimVersion,
        @NotNull ClaimType claimType,
        @NotBlank String frequencyCode,
        String originalClaimNumber,
        @NotBlank String clearinghouse,

        @NotNull @Valid Submitter submitter,
        @NotNull @Valid Receiver receiver,
        @NotNull @Valid BillingProvider billingProvider,
        @Valid RenderingProvider renderingProvider,
        @Valid ReferringProvider referringProvider,
        @Valid ServiceFacility serviceFacility,
        @Valid PayToProvider payToProvider,

        @NotNull @Valid Subscriber subscriber,
        @Valid Patient patient,
        @NotNull @Valid Payer payer,

        @NotBlank String claimFilingIndicator,
        @NotBlank String patientControlNumber,
        @NotNull @Positive BigDecimal totalCharge,
        @NotBlank String placeOfService,
        @NotNull LocalDate serviceDateFrom,
        @NotNull LocalDate serviceDateTo,
        String priorAuthNumber,

        @Valid Institutional institutional,

        @NotNull List<@Valid Diagnosis> diagnoses,
        @NotNull List<@Valid ServiceLine> serviceLines,
        List<@Valid OtherPayer> otherPayers
) {
    public boolean hasDistinctPatient() {
        return patient != null;
    }
}
