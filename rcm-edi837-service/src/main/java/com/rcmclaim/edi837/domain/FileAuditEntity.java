package com.rcmclaim.edi837.domain;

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

@Entity
@Table(name = "file_audit", schema = "edi")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FileAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "clearinghouse", nullable = false, length = 50)
    private String clearinghouse;

    @Column(name = "isa13", nullable = false, length = 9)
    private String isa13;

    @Column(name = "gs06", nullable = false, length = 9)
    private String gs06;

    @Column(name = "claim_count", nullable = false)
    private int claimCount;

    @Column(name = "total_charge", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalCharge;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "status", nullable = false, length = 30)
    private String status;

    public FileAuditEntity(String fileName, String clearinghouse, String isa13, String gs06,
                            int claimCount, BigDecimal totalCharge, String status) {
        this.fileName = fileName;
        this.clearinghouse = clearinghouse;
        this.isa13 = isa13;
        this.gs06 = gs06;
        this.claimCount = claimCount;
        this.totalCharge = totalCharge;
        this.status = status;
        this.createdAt = Instant.now();
    }
}
