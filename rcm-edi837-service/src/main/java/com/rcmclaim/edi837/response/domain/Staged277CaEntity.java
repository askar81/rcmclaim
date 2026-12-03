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

/**
 * One claim-level status (STC segment) within a 277CA claim acknowledgment, associated
 * with the patient control number from the nearest preceding REF segment in the same
 * claim status loop.
 */
@Entity
@Table(name = "staged_277ca", schema = "staging")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Staged277CaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "response_file_id", nullable = false)
    private Long responseFileId;

    @Column(name = "patient_control_number", length = 50)
    private String patientControlNumber;

    /** STC01-1: health care claim status category code. */
    @Column(name = "status_category_code", length = 10)
    private String statusCategoryCode;

    /** STC01-2: health care claim status code. */
    @Column(name = "status_code", length = 10)
    private String statusCode;

    /** STC01-3: entity identifier code, nullable. */
    @Column(name = "entity_code", length = 10)
    private String entityCode;

    /** STC02, raw CCYYMMDD as received. */
    @Column(name = "status_date", length = 8)
    private String statusDate;

    @Column(name = "total_charge_amount", precision = 12, scale = 2)
    private BigDecimal totalChargeAmount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Staged277CaEntity(Long responseFileId, String patientControlNumber, String statusCategoryCode,
                              String statusCode, String entityCode, String statusDate, BigDecimal totalChargeAmount) {
        this.responseFileId = responseFileId;
        this.patientControlNumber = patientControlNumber;
        this.statusCategoryCode = statusCategoryCode;
        this.statusCode = statusCode;
        this.entityCode = entityCode;
        this.statusDate = statusDate;
        this.totalChargeAmount = totalChargeAmount;
        this.createdAt = Instant.now();
    }
}
