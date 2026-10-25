package com.rcmclaim.edi837.domain;

import com.rcmclaim.common.claim.ClaimStatus;
import com.rcmclaim.common.claim.ClaimType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "edi_claims", schema = "edi",
        uniqueConstraints = @UniqueConstraint(name = "uq_edi_claims_claim_id_version", columnNames = {"claim_id", "claim_version"}))
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EdiClaimEntity {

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

    @Column(name = "clearinghouse", nullable = false, length = 50)
    private String clearinghouse;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ClaimStatus status;

    @Column(name = "raw_json", nullable = false)
    private String rawJson;

    @Column(name = "file_name", length = 255)
    private String fileName;

    @Column(name = "isa13", length = 9)
    private String isa13;

    @Column(name = "gs06", length = 9)
    private String gs06;

    @Column(name = "st02", length = 9)
    private String st02;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "lock_version", nullable = false)
    private long lockVersion;

    public EdiClaimEntity(String claimId, Integer claimVersion, ClaimType claimType, String clearinghouse,
                           ClaimStatus status, String rawJson) {
        this.claimId = claimId;
        this.claimVersion = claimVersion;
        this.claimType = claimType;
        this.clearinghouse = clearinghouse;
        this.status = status;
        this.rawJson = rawJson;
        this.retryCount = 0;
        Instant now = Instant.now();
        this.receivedAt = now;
        this.updatedAt = now;
    }

    public void markFileGenerated(String fileName, String isa13, String gs06, String st02) {
        this.status = ClaimStatus.FILE_GENERATED;
        this.fileName = fileName;
        this.isa13 = isa13;
        this.gs06 = gs06;
        this.st02 = st02;
        this.errorMessage = null;
        this.updatedAt = Instant.now();
    }

    public void markGenerationFailed(String errorMessage) {
        this.status = ClaimStatus.GENERATION_FAILED;
        this.errorMessage = errorMessage;
        this.updatedAt = Instant.now();
    }

    public void markReadyForRetry() {
        this.status = ClaimStatus.READY_FOR_837;
        this.retryCount += 1;
        this.updatedAt = Instant.now();
    }
}
