CREATE SCHEMA IF NOT EXISTS staging;

CREATE TABLE staging.response_files (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    clearinghouse VARCHAR(50) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    transaction_set_type VARCHAR(30) NOT NULL,
    status VARCHAR(20) NOT NULL,
    raw_content TEXT NOT NULL,
    error_message TEXT,
    retry_count INT NOT NULL DEFAULT 0,
    received_at TIMESTAMP NOT NULL,
    staged_at TIMESTAMP,
    updated_at TIMESTAMP NOT NULL,
    lock_version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_response_files_clearinghouse_file_name UNIQUE (clearinghouse, file_name)
);

CREATE INDEX idx_response_files_status ON staging.response_files (status);

CREATE TABLE staging.staged_999 (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    response_file_id BIGINT NOT NULL,
    functional_group_control_number VARCHAR(9),
    transaction_set_identifier_code VARCHAR(10),
    transaction_set_control_number VARCHAR(9),
    transaction_set_ack_code VARCHAR(1),
    group_ack_code VARCHAR(1),
    syntax_error_codes TEXT,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_staged_999_response_file_id ON staging.staged_999 (response_file_id);

CREATE TABLE staging.staged_277ca (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    response_file_id BIGINT NOT NULL,
    patient_control_number VARCHAR(50),
    status_category_code VARCHAR(10),
    status_code VARCHAR(10),
    entity_code VARCHAR(10),
    status_date VARCHAR(8),
    total_charge_amount NUMERIC(12,2),
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_staged_277ca_response_file_id ON staging.staged_277ca (response_file_id);
CREATE INDEX idx_staged_277ca_patient_control_number ON staging.staged_277ca (patient_control_number);

CREATE TABLE staging.staged_835 (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    response_file_id BIGINT NOT NULL,
    patient_control_number VARCHAR(50),
    claim_status_code VARCHAR(5),
    total_charge_amount NUMERIC(12,2),
    paid_amount NUMERIC(12,2),
    patient_responsibility_amount NUMERIC(12,2),
    payer_claim_control_number VARCHAR(50),
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_staged_835_response_file_id ON staging.staged_835 (response_file_id);
CREATE INDEX idx_staged_835_patient_control_number ON staging.staged_835 (patient_control_number);
