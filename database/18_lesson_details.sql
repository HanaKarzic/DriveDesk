USE drivedesk_db;

-- Stari casovi zadrzavaju postojece podatke; nepoznati detalji ostaju NULL.
SET @col_duration_minutes = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'lessons'
      AND COLUMN_NAME = 'duration_minutes'
);
SET @sql_duration_minutes = IF(
    @col_duration_minutes = 0,
    'ALTER TABLE lessons ADD COLUMN duration_minutes INT NULL',
    'SELECT 1'
);
PREPARE stmt_duration_minutes FROM @sql_duration_minutes;
EXECUTE stmt_duration_minutes;
DEALLOCATE PREPARE stmt_duration_minutes;

SET @col_vehicle = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'lessons'
      AND COLUMN_NAME = 'vehicle'
);
SET @sql_vehicle = IF(
    @col_vehicle = 0,
    'ALTER TABLE lessons ADD COLUMN vehicle VARCHAR(100) NULL',
    'SELECT 1'
);
PREPARE stmt_vehicle FROM @sql_vehicle;
EXECUTE stmt_vehicle;
DEALLOCATE PREPARE stmt_vehicle;

SET @col_notes = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'lessons'
      AND COLUMN_NAME = 'notes'
);
SET @sql_notes = IF(
    @col_notes = 0,
    'ALTER TABLE lessons ADD COLUMN notes VARCHAR(255) NULL',
    'SELECT 1'
);
PREPARE stmt_notes FROM @sql_notes;
EXECUTE stmt_notes;
DEALLOCATE PREPARE stmt_notes;
