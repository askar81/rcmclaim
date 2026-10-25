CREATE SCHEMA IF NOT EXISTS intake;

CREATE TABLE intake.claims (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    claim_id VARCHAR(64) NOT NULL,
    claim_version INT NOT NULL,
    claim_type VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,
    clearinghouse VARCHAR(50) NOT NULL,
    patient_control_number VARCHAR(50) NOT NULL,
    total_charge NUMERIC(12,2) NOT NULL,
    raw_json TEXT NOT NULL,
    rejection_reasons TEXT,
    received_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    lock_version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_claims_claim_id_version UNIQUE (claim_id, claim_version)
);

CREATE INDEX idx_claims_status ON intake.claims (status);
CREATE INDEX idx_claims_claim_id ON intake.claims (claim_id);
