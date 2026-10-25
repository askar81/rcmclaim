CREATE SCHEMA IF NOT EXISTS edi;

CREATE TABLE edi.edi_claims (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    claim_id VARCHAR(64) NOT NULL,
    claim_version INT NOT NULL,
    claim_type VARCHAR(20) NOT NULL,
    clearinghouse VARCHAR(50) NOT NULL,
    status VARCHAR(30) NOT NULL,
    raw_json TEXT NOT NULL,
    file_name VARCHAR(255),
    isa13 VARCHAR(9),
    gs06 VARCHAR(9),
    st02 VARCHAR(9),
    error_message TEXT,
    retry_count INT NOT NULL DEFAULT 0,
    received_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    lock_version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_edi_claims_claim_id_version UNIQUE (claim_id, claim_version)
);

CREATE INDEX idx_edi_claims_status ON edi.edi_claims (status);

CREATE TABLE edi.file_audit (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    file_name VARCHAR(255) NOT NULL,
    clearinghouse VARCHAR(50) NOT NULL,
    isa13 VARCHAR(9) NOT NULL,
    gs06 VARCHAR(9) NOT NULL,
    claim_count INT NOT NULL,
    total_charge NUMERIC(14,2) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    status VARCHAR(30) NOT NULL
);

CREATE TABLE edi.control_numbers (
    id VARCHAR(80) PRIMARY KEY,
    clearinghouse VARCHAR(50) NOT NULL,
    counter_type VARCHAR(10) NOT NULL,
    current_value BIGINT NOT NULL
);

CREATE TABLE edi.shedlock (
    name VARCHAR(64) NOT NULL PRIMARY KEY,
    lock_until TIMESTAMP NOT NULL,
    locked_at TIMESTAMP NOT NULL,
    locked_by VARCHAR(255) NOT NULL
);
