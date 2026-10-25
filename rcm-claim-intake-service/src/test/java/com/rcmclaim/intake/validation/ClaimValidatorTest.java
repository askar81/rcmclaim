package com.rcmclaim.intake.validation;

import com.rcmclaim.common.claim.ClaimMessage;
import com.rcmclaim.common.claim.Diagnosis;
import com.rcmclaim.common.claim.Institutional;
import com.rcmclaim.common.claim.ServiceLine;
import com.rcmclaim.common.error.ErrorCode;
import com.rcmclaim.intake.TestClaims;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class ClaimValidatorTest {

    private final ClaimValidator validator = new ClaimValidator(
            Validation.buildDefaultValidatorFactory().getValidator());

    @Test
    void acceptsValidProfessionalClaim() {
        ClaimValidationResult result = validator.validate(TestClaims.professional());
        assertThat(result.isValid()).isTrue();
    }

    @Test
    void acceptsValidInstitutionalClaim() {
        ClaimValidationResult result = validator.validate(TestClaims.institutional());
        assertThat(result.isValid()).isTrue();
    }

    @Test
    void rejectsInvalidNpi() {
        ClaimMessage claim = withBillingNpi(TestClaims.professional(), "0000000000");
        ClaimValidationResult result = validator.validate(claim);
        assertThat(result.errors()).anySatisfy(e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_NPI));
    }

    @Test
    void rejectsTotalChargeMismatch() {
        ClaimMessage base = TestClaims.professional();
        ClaimMessage claim = new ClaimMessage(
                base.claimId(), base.claimVersion(), base.claimType(), base.frequencyCode(), base.originalClaimNumber(),
                base.clearinghouse(), base.submitter(), base.receiver(), base.billingProvider(), base.renderingProvider(),
                base.referringProvider(), base.serviceFacility(), base.payToProvider(), base.subscriber(), base.patient(),
                base.payer(), base.claimFilingIndicator(), base.patientControlNumber(), new BigDecimal("999.99"),
                base.placeOfService(), base.serviceDateFrom(), base.serviceDateTo(), base.priorAuthNumber(),
                base.institutional(), base.diagnoses(), base.serviceLines(), base.otherPayers());

        ClaimValidationResult result = validator.validate(claim);
        assertThat(result.errors()).anySatisfy(e -> assertThat(e.code()).isEqualTo(ErrorCode.TOTAL_CHARGE_MISMATCH));
    }

    @Test
    void rejectsTooManyDiagnosesForProfessional() {
        ClaimMessage base = TestClaims.professional();
        List<Diagnosis> tooMany = IntStream.rangeClosed(1, 13)
                .mapToObj(i -> new Diagnosis("A" + i, i))
                .toList();
        ClaimMessage claim = withDiagnoses(base, tooMany);

        ClaimValidationResult result = validator.validate(claim);
        assertThat(result.errors()).anySatisfy(e -> assertThat(e.code()).isEqualTo(ErrorCode.TOO_MANY_DIAGNOSES));
    }

    @Test
    void rejectsInvalidDiagnosisPointer() {
        ClaimMessage base = TestClaims.professional();
        ServiceLine badLine = new ServiceLine(1, "99215", List.of(), null, new BigDecimal("210.00"), BigDecimal.ONE,
                "UN", LocalDate.of(2026, 2, 17), List.of(9), null);
        ClaimMessage claim = withServiceLines(base, List.of(badLine), new BigDecimal("210.00"));

        ClaimValidationResult result = validator.validate(claim);
        assertThat(result.errors()).anySatisfy(e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_DIAGNOSIS_POINTER));
    }

    @Test
    void rejectsMissingOriginalClaimNumberWhenFrequencyCodeIsReplacement() {
        ClaimMessage base = TestClaims.professional();
        ClaimMessage claim = new ClaimMessage(
                base.claimId(), base.claimVersion(), base.claimType(), "7", null,
                base.clearinghouse(), base.submitter(), base.receiver(), base.billingProvider(), base.renderingProvider(),
                base.referringProvider(), base.serviceFacility(), base.payToProvider(), base.subscriber(), base.patient(),
                base.payer(), base.claimFilingIndicator(), base.patientControlNumber(), base.totalCharge(),
                base.placeOfService(), base.serviceDateFrom(), base.serviceDateTo(), base.priorAuthNumber(),
                base.institutional(), base.diagnoses(), base.serviceLines(), base.otherPayers());

        ClaimValidationResult result = validator.validate(claim);
        assertThat(result.errors()).anySatisfy(e -> assertThat(e.code()).isEqualTo(ErrorCode.MISSING_ORIGINAL_CLAIM_NUMBER));
    }

    @Test
    void rejectsInstitutionalClaimMissingInstitutionalFields() {
        ClaimMessage base = TestClaims.institutional();
        ClaimMessage claim = new ClaimMessage(
                base.claimId(), base.claimVersion(), base.claimType(), base.frequencyCode(), base.originalClaimNumber(),
                base.clearinghouse(), base.submitter(), base.receiver(), base.billingProvider(), base.renderingProvider(),
                base.referringProvider(), base.serviceFacility(), base.payToProvider(), base.subscriber(), base.patient(),
                base.payer(), base.claimFilingIndicator(), base.patientControlNumber(), base.totalCharge(),
                base.placeOfService(), base.serviceDateFrom(), base.serviceDateTo(), base.priorAuthNumber(),
                null, base.diagnoses(), base.serviceLines(), base.otherPayers());

        ClaimValidationResult result = validator.validate(claim);
        assertThat(result.errors()).anySatisfy(e -> assertThat(e.code()).isEqualTo(ErrorCode.MISSING_INSTITUTIONAL_FIELDS));
    }

    @Test
    void rejectsDischargeDateBeforeAdmissionDate() {
        ClaimMessage base = TestClaims.institutional();
        Institutional badInstitutional = new Institutional("111",
                LocalDate.of(2026, 3, 5), LocalDate.of(2026, 3, 1), "1", "7", "01");
        ClaimMessage claim = new ClaimMessage(
                base.claimId(), base.claimVersion(), base.claimType(), base.frequencyCode(), base.originalClaimNumber(),
                base.clearinghouse(), base.submitter(), base.receiver(), base.billingProvider(), base.renderingProvider(),
                base.referringProvider(), base.serviceFacility(), base.payToProvider(), base.subscriber(), base.patient(),
                base.payer(), base.claimFilingIndicator(), base.patientControlNumber(), base.totalCharge(),
                base.placeOfService(), base.serviceDateFrom(), base.serviceDateTo(), base.priorAuthNumber(),
                badInstitutional, base.diagnoses(), base.serviceLines(), base.otherPayers());

        ClaimValidationResult result = validator.validate(claim);
        assertThat(result.errors()).anySatisfy(e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_DATE_ORDER));
    }

    private static ClaimMessage withBillingNpi(ClaimMessage base, String npi) {
        var provider = new com.rcmclaim.common.claim.BillingProvider(
                base.billingProvider().organizationName(), npi, base.billingProvider().taxId(),
                base.billingProvider().taxonomyCode(), base.billingProvider().address());
        return new ClaimMessage(
                base.claimId(), base.claimVersion(), base.claimType(), base.frequencyCode(), base.originalClaimNumber(),
                base.clearinghouse(), base.submitter(), base.receiver(), provider, base.renderingProvider(),
                base.referringProvider(), base.serviceFacility(), base.payToProvider(), base.subscriber(), base.patient(),
                base.payer(), base.claimFilingIndicator(), base.patientControlNumber(), base.totalCharge(),
                base.placeOfService(), base.serviceDateFrom(), base.serviceDateTo(), base.priorAuthNumber(),
                base.institutional(), base.diagnoses(), base.serviceLines(), base.otherPayers());
    }

    private static ClaimMessage withDiagnoses(ClaimMessage base, List<Diagnosis> diagnoses) {
        return new ClaimMessage(
                base.claimId(), base.claimVersion(), base.claimType(), base.frequencyCode(), base.originalClaimNumber(),
                base.clearinghouse(), base.submitter(), base.receiver(), base.billingProvider(), base.renderingProvider(),
                base.referringProvider(), base.serviceFacility(), base.payToProvider(), base.subscriber(), base.patient(),
                base.payer(), base.claimFilingIndicator(), base.patientControlNumber(), base.totalCharge(),
                base.placeOfService(), base.serviceDateFrom(), base.serviceDateTo(), base.priorAuthNumber(),
                base.institutional(), diagnoses, base.serviceLines(), base.otherPayers());
    }

    private static ClaimMessage withServiceLines(ClaimMessage base, List<ServiceLine> lines, BigDecimal totalCharge) {
        return new ClaimMessage(
                base.claimId(), base.claimVersion(), base.claimType(), base.frequencyCode(), base.originalClaimNumber(),
                base.clearinghouse(), base.submitter(), base.receiver(), base.billingProvider(), base.renderingProvider(),
                base.referringProvider(), base.serviceFacility(), base.payToProvider(), base.subscriber(), base.patient(),
                base.payer(), base.claimFilingIndicator(), base.patientControlNumber(), totalCharge,
                base.placeOfService(), base.serviceDateFrom(), base.serviceDateTo(), base.priorAuthNumber(),
                base.institutional(), base.diagnoses(), lines, base.otherPayers());
    }
}
