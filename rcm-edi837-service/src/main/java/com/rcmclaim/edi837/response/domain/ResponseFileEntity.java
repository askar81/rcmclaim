package com.rcmclaim.edi837.response.domain;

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

/**
 * One ingested clearinghouse response file. Ingestion (reading the file off disk into
 * {@code rawContent}) and staging (parsing {@code rawContent} into a type-specific
 * staging table) are separate, independently retryable steps -- a file that fails to
 * parse stays here with status FAILED and can be retried from the stored raw content
 * without needing the original file still on disk.
 */
@Entity
@Table(name = "response_files", schema = "staging",
        uniqueConstraints = @UniqueConstraint(name = "uq_response_files_clearinghouse_file_name",
                columnNames = {"clearinghouse", "file_name"}))
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ResponseFileEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "clearinghouse", nullable = false, length = 50)
    private String clearinghouse;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_set_type", nullable = false, length = 30)
    private TransactionSetType transactionSetType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ResponseFileStatus status;

    @Column(name = "raw_content", nullable = false)
    private String rawContent;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "staged_at")
    private Instant stagedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "lock_version", nullable = false)
    private long lockVersion;

    public ResponseFileEntity(String clearinghouse, String fileName, String rawContent) {
        this.clearinghouse = clearinghouse;
        this.fileName = fileName;
        this.rawContent = rawContent;
        this.transactionSetType = TransactionSetType.UNKNOWN;
        this.status = ResponseFileStatus.PENDING;
        this.retryCount = 0;
        Instant now = Instant.now();
        this.receivedAt = now;
        this.updatedAt = now;
    }

    public void markStaged(TransactionSetType type) {
        this.transactionSetType = type;
        this.status = ResponseFileStatus.STAGED;
        this.errorMessage = null;
        Instant now = Instant.now();
        this.stagedAt = now;
        this.updatedAt = now;
    }

    public void markFailed(TransactionSetType type, String errorMessage) {
        this.transactionSetType = type;
        this.status = ResponseFileStatus.FAILED;
        this.errorMessage = errorMessage;
        this.retryCount += 1;
        this.updatedAt = Instant.now();
    }

    public void resetForReprocessing() {
        this.status = ResponseFileStatus.PENDING;
        this.errorMessage = null;
        this.updatedAt = Instant.now();
    }
}
