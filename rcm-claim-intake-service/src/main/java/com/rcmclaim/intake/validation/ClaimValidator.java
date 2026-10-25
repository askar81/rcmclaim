package com.rcmclaim.intake.validation;

import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.common.claim.ClaimType;
import com.rcmclaim.common.claim.Diagnosis;
import com.rcmclaim.common.claim.Institutional;
import com.rcmclaim.common.claim.ServiceLine;
import com.rcmclaim.common.error.ErrorCode;
import com.rcmclaim.common.error.ValidationError;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Structural checks (required fields, formats) come from Jakarta Bean Validation
 * annotations on the {@code rcm-common} claim records. This class adds the
 * cross-field business rules that annotations alone cannot express.
 */
@Component
public class ClaimValidator {

    private static final int MAX_PROFESSIONAL_DIAGNOSES = 12;
    private static final int MAX_PROFESSIONAL_SERVICE_LINES = 50;
    private static final int MAX_INSTITUTIONAL_SERVICE_LINES = 999;

    private final Validator beanValidator;

    public ClaimValidator(Validator beanValidator) {
        this.beanValidator = beanValidator;
    }

    public ClaimValidationResult validate(ClaimMessage claim) {
        List<ValidationError> errors = new ArrayList<>();

        for (ConstraintViolation<ClaimMessage> violation : beanValidator.validate(claim)) {
            errors.add(new ValidationError(ErrorCode.MISSING_REQUIRED_FIELD,
                    violation.getPropertyPath().toString(), violation.getMessage()));
        }

        validateNpis(claim, errors);
        validateTaxId(claim, errors);
        validateTotalCharge(claim, errors);
        validateDiagnoses(claim, errors);
        validateServiceLines(claim, errors);
        validateDates(claim, errors);
        validateFrequencyCode(claim, errors);
        validateInstitutional(claim, errors);

        return new ClaimValidationResult(errors);
    }

    private void validateNpis(ClaimMessage claim, List<ValidationError> errors) {
        checkNpi(claim.billingProvider() == null ? null : claim.billingProvider().npi(), "billingProvider.npi", errors);
        if (claim.renderingProvider() != null) {
            checkNpi(claim.renderingProvider().npi(), "renderingProvider.npi", errors);
        }
        if (claim.referringProvider() != null) {
            checkNpi(claim.referringProvider().npi(), "referringProvider.npi", errors);
        }
        if (claim.serviceFacility() != null && claim.serviceFacility().npi() != null) {
            checkNpi(claim.serviceFacility().npi(), "serviceFacility.npi", errors);
        }
        if (claim.payToProvider() != null && claim.payToProvider().npi() != null) {
            checkNpi(claim.payToProvider().npi(), "payToProvider.npi", errors);
        }
    }

    private void checkNpi(String npi, String field, List<ValidationError> errors) {
        if (npi != null && !NpiValidator.isValid(npi)) {
            errors.add(new ValidationError(ErrorCode.INVALID_NPI, field, "NPI " + npi + " fails the Luhn check digit"));
        }
    }

    private void validateTaxId(ClaimMessage claim, List<ValidationError> errors) {
        if (claim.billingProvider() != null && claim.billingProvider().taxId() != null
                && !claim.billingProvider().taxId().matches("\\d{9}")) {
            errors.add(new ValidationError(ErrorCode.INVALID_TAX_ID, "billingProvider.taxId",
                    "Tax ID must be exactly 9 digits"));
        }
    }

    private void validateTotalCharge(ClaimMessage claim, List<ValidationError> errors) {
        if (claim.serviceLines() == null || claim.totalCharge() == null) {
            return;
        }
        BigDecimal sum = claim.serviceLines().stream()
                .map(ServiceLine::chargeAmount)
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (claim.totalCharge().compareTo(sum) != 0) {
            errors.add(new ValidationError(ErrorCode.TOTAL_CHARGE_MISMATCH, "totalCharge",
                    "totalCharge " + claim.totalCharge() + " does not equal the sum of line charges " + sum));
        }
    }

    private void validateDiagnoses(ClaimMessage claim, List<ValidationError> errors) {
        List<Diagnosis> diagnoses = claim.diagnoses();
        if (diagnoses == null) {
            return;
        }
        if (claim.claimType() == ClaimType.PROFESSIONAL && diagnoses.size() > MAX_PROFESSIONAL_DIAGNOSES) {
            errors.add(new ValidationError(ErrorCode.TOO_MANY_DIAGNOSES, "diagnoses",
                    "837P allows at most " + MAX_PROFESSIONAL_DIAGNOSES + " diagnoses, found " + diagnoses.size()));
        }

        Set<Integer> validPointers = diagnoses.stream().map(Diagnosis::pointer).collect(java.util.stream.Collectors.toSet());
        if (claim.serviceLines() != null) {
            for (ServiceLine line : claim.serviceLines()) {
                if (line.diagnosisPointers() == null) {
                    continue;
                }
                for (Integer pointer : line.diagnosisPointers()) {
                    if (!validPointers.contains(pointer)) {
                        errors.add(new ValidationError(ErrorCode.INVALID_DIAGNOSIS_POINTER,
                                "serviceLines[" + line.lineNumber() + "].diagnosisPointers",
                                "Pointer " + pointer + " does not reference a diagnosis on this claim"));
                    }
                }
            }
        }
    }

    private void validateServiceLines(ClaimMessage claim, List<ValidationError> errors) {
        if (claim.serviceLines() == null) {
            return;
        }
        int max = claim.claimType() == ClaimType.INSTITUTIONAL ? MAX_INSTITUTIONAL_SERVICE_LINES : MAX_PROFESSIONAL_SERVICE_LINES;
        if (claim.serviceLines().size() > max) {
            errors.add(new ValidationError(ErrorCode.TOO_MANY_SERVICE_LINES, "serviceLines",
                    "Claim type " + claim.claimType() + " allows at most " + max + " service lines, found "
                            + claim.serviceLines().size()));
        }
    }

    private void validateDates(ClaimMessage claim, List<ValidationError> errors) {
        LocalDate from = claim.serviceDateFrom();
        LocalDate to = claim.serviceDateTo();
        if (from != null && to != null && from.isAfter(to)) {
            errors.add(new ValidationError(ErrorCode.INVALID_DATE_ORDER, "serviceDateFrom",
                    "serviceDateFrom " + from + " is after serviceDateTo " + to));
        }

        Institutional institutional = claim.institutional();
        if (institutional == null) {
            return;
        }
        LocalDate admission = institutional.admissionDate();
        LocalDate discharge = institutional.dischargeDate();
        if (admission != null && discharge != null && admission.isAfter(discharge)) {
            errors.add(new ValidationError(ErrorCode.INVALID_DATE_ORDER, "institutional.admissionDate",
                    "admissionDate " + admission + " is after dischargeDate " + discharge));
        }
        if (admission != null && from != null && admission.isAfter(from)) {
            errors.add(new ValidationError(ErrorCode.INVALID_DATE_ORDER, "institutional.admissionDate",
                    "admissionDate " + admission + " is after serviceDateFrom " + from));
        }
        if (discharge != null && to != null && discharge.isBefore(to)) {
            errors.add(new ValidationError(ErrorCode.INVALID_DATE_ORDER, "institutional.dischargeDate",
                    "dischargeDate " + discharge + " is before serviceDateTo " + to));
        }
    }

    private void validateFrequencyCode(ClaimMessage claim, List<ValidationError> errors) {
        if (("7".equals(claim.frequencyCode()) || "8".equals(claim.frequencyCode()))
                && (claim.originalClaimNumber() == null || claim.originalClaimNumber().isBlank())) {
            errors.add(new ValidationError(ErrorCode.MISSING_ORIGINAL_CLAIM_NUMBER, "originalClaimNumber",
                    "originalClaimNumber is required when frequencyCode is 7 or 8"));
        }
    }

    private void validateInstitutional(ClaimMessage claim, List<ValidationError> errors) {
        if (claim.claimType() != ClaimType.INSTITUTIONAL) {
            return;
        }
        Institutional institutional = claim.institutional();
        if (institutional == null
                || institutional.typeOfBill() == null
                || institutional.admissionDate() == null
                || institutional.admissionType() == null
                || institutional.admissionSource() == null
                || institutional.patientStatus() == null) {
            errors.add(new ValidationError(ErrorCode.MISSING_INSTITUTIONAL_FIELDS, "institutional",
                    "typeOfBill, admissionDate, admissionType, admissionSource and patientStatus are required for 837I claims"));
        }
    }
}
