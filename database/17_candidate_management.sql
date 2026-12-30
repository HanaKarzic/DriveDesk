USE drivedesk_db;

ALTER TABLE candidates
    ADD COLUMN is_archived BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN contract_number VARCHAR(50) NULL,
    ADD COLUMN theory_status
        ENUM('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED') NULL,
    ADD COLUMN driving_status
        ENUM('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED') NULL;