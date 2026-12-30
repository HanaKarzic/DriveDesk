USE drivedesk_db;

SET @col_is_archived = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'candidates'
      AND COLUMN_NAME = 'is_archived'
);
SET @sql_is_archived = IF(
    @col_is_archived = 0,
    'ALTER TABLE candidates ADD COLUMN is_archived BOOLEAN NOT NULL DEFAULT FALSE',
    'SELECT 1'
);
PREPARE stmt_is_archived FROM @sql_is_archived;
EXECUTE stmt_is_archived;
DEALLOCATE PREPARE stmt_is_archived;

SET @col_contract_number = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'candidates'
      AND COLUMN_NAME = 'contract_number'
);
SET @sql_contract_number = IF(
    @col_contract_number = 0,
    'ALTER TABLE candidates ADD COLUMN contract_number VARCHAR(50) NULL',
    'SELECT 1'
);
PREPARE stmt_contract_number FROM @sql_contract_number;
EXECUTE stmt_contract_number;
DEALLOCATE PREPARE stmt_contract_number;

SET @col_theory_status = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'candidates'
      AND COLUMN_NAME = 'theory_status'
);
SET @sql_theory_status = IF(
    @col_theory_status = 0,
    "ALTER TABLE candidates ADD COLUMN theory_status ENUM('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED') NULL",
    'SELECT 1'
);
PREPARE stmt_theory_status FROM @sql_theory_status;
EXECUTE stmt_theory_status;
DEALLOCATE PREPARE stmt_theory_status;

SET @col_driving_status = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'candidates'
      AND COLUMN_NAME = 'driving_status'
);
SET @sql_driving_status = IF(
    @col_driving_status = 0,
    "ALTER TABLE candidates ADD COLUMN driving_status ENUM('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED') NULL",
    'SELECT 1'
);
PREPARE stmt_driving_status FROM @sql_driving_status;
EXECUTE stmt_driving_status;
DEALLOCATE PREPARE stmt_driving_status;