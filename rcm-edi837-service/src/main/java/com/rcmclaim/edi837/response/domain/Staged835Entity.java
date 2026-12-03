package com.rcmclaim.edi837.response.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** One claim payment/denial (CLP segment) within an 835 remittance advice. */
@Entity
@Table(name = "staged_835", schema = "staging")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Staged835Entity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "response_file_id", nullable = false)
    private Long responseFileId;

    /** CLP01: the patientControlNumber we submitted on the original 837 claim. */
    @Column(name = "patient_control_number", length = 50)
    private String patientControlNumber;

    @Column(name = "claim_status_code", length = 5)
    private String claimStatusCode;

    @Column(name = "total_charge_amount", precision = 12, scale = 2)
    private BigDecimal totalChargeAmount;

    @Column(name = "paid_amount", precision = 12, scale = 2)
    private BigDecimal paidAmount;

    @Column(name = "patient_responsibility_amount", precision = 12, scale = 2)
    private BigDecimal patientResponsibilityAmount;

    @Column(name = "payer_claim_control_number", length = 50)
    private String payerClaimControlNumber;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Staged835Entity(Long responseFileId, String patientControlNumber, String claimStatusCode,
                            BigDecimal totalChargeAmount, BigDecimal paidAmount,
                            BigDecimal patientResponsibilityAmount, String payerClaimControlNumber) {
        this.responseFileId = responseFileId;
        this.patientControlNumber = patientControlNumber;
        this.claimStatusCode = claimStatusCode;
        this.totalChargeAmount = totalChargeAmount;
        this.paidAmount = paidAmount;
        this.patientResponsibilityAmount = patientResponsibilityAmount;
        this.payerClaimControlNumber = payerClaimControlNumber;
        this.createdAt = Instant.now();
    }
}
