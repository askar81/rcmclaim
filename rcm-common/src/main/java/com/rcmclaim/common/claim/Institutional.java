package com.rcmclaim.common.claim;

import java.time.LocalDate;

/**
 * Required when {@link ClaimMessage#claimType()} is {@link ClaimType#INSTITUTIONAL};
 * enforced by the custom cross-field validator, not by annotations here.
 */
public record Institutional(
        String typeOfBill,
        LocalDate admissionDate,
        LocalDate dischargeDate,
        String admissionType,
        String admissionSource,
        String patientStatus
) {
}
