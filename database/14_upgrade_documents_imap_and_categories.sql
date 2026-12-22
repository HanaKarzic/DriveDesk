USE drivedesk_db;

ALTER TABLE documents
    MODIFY COLUMN category VARCHAR(50) NOT NULL DEFAULT 'OSTALO';

SET @doc_instructor_col = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'documents'
      AND COLUMN_NAME = 'instructor_id'
);

SET @doc_instructor_sql = IF(
    @doc_instructor_col = 0,
    'ALTER TABLE documents ADD COLUMN instructor_id INT NULL AFTER candidate_id',
    'SELECT 1'
);

PREPARE doc_instr_stmt FROM @doc_instructor_sql;
EXECUTE doc_instr_stmt;
DEALLOCATE PREPARE doc_instr_stmt;

SET @doc_source_col = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'documents'
      AND COLUMN_NAME = 'source'
);

SET @doc_source_sql = IF(
    @doc_source_col = 0,
    'ALTER TABLE documents ADD COLUMN source VARCHAR(30) NOT NULL DEFAULT ''MANUAL'' AFTER instructor_id',
    'SELECT 1'
);

PREPARE doc_source_stmt FROM @doc_source_sql;
EXECUTE doc_source_stmt;
DEALLOCATE PREPARE doc_source_stmt;

CREATE TABLE IF NOT EXISTS processed_emails (
    processed_email_id INT AUTO_INCREMENT PRIMARY KEY,
    message_uid VARCHAR(255) NOT NULL UNIQUE,
    sender_email VARCHAR(160),
    subject VARCHAR(255),
    documents_saved INT NOT NULL DEFAULT 0,
    processed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;
