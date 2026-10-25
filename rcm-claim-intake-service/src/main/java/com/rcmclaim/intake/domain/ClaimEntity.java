package com.rcmclaim.intake.domain;

import com.rcmclaim.common.claim.ClaimStatus;
import com.rcmclaim.common.claim.ClaimType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "claims", schema = "intake",
        uniqueConstraints = @UniqueConstraint(name = "uq_claims_claim_id_version", columnNames = {"claim_id", "claim_version"}))
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ClaimEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "claim_id", nullable = false, length = 64)
    private String claimId;

    @Column(name = "claim_version", nullable = false)
    private Integer claimVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "claim_type", nullable = false, length = 20)
    private ClaimType claimType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ClaimStatus status;

    @Column(name = "clearinghouse", nullable = false, length = 50)
    private String clearinghouse;

    @Column(name = "patient_control_number", nullable = false, length = 50)
    private String patientControlNumber;

    @Column(name = "total_charge", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalCharge;

    @Lob
    @Column(name = "raw_json", nullable = false)
    private String rawJson;

    @Lob
    @Column(name = "rejection_reasons")
    private String rejectionReasons;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "lock_version", nullable = false)
    private long lockVersion;

    public ClaimEntity(String claimId, Integer claimVersion, ClaimType claimType, ClaimStatus status,
                        String clearinghouse, String patientControlNumber, BigDecimal totalCharge,
                        String rawJson, String rejectionReasons) {
        this.claimId = claimId;
        this.claimVersion = claimVersion;
        this.claimType = claimType;
        this.status = status;
        this.clearinghouse = clearinghouse;
        this.patientControlNumber = patientControlNumber;
        this.totalCharge = totalCharge;
        this.rawJson = rawJson;
        this.rejectionReasons = rejectionReasons;
        Instant now = Instant.now();
        this.receivedAt = now;
        this.updatedAt = now;
    }
}
