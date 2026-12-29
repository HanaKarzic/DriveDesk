USE drivedesk_db;

-- Stari casovi zadrzavaju postojece podatke; nepoznati detalji ostaju NULL.
ALTER TABLE lessons
    ADD COLUMN duration_minutes INT NULL,
    ADD COLUMN vehicle VARCHAR(100) NULL,
    ADD COLUMN notes VARCHAR(255) NULL;
