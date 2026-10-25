package com.rcmclaim.common.claim;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public record Subscriber(
        @NotBlank String memberId,
        String groupNumber,
        @NotBlank String relationshipToPatient,
        @NotBlank String lastName,
        @NotBlank String firstName,
        @NotNull LocalDate dob,
        @NotBlank @Pattern(regexp = "[MFU]") String gender,
        @NotNull @Valid Address address
) {
}
