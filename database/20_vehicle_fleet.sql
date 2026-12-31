-- Vozni park: samo struktura, bez automatskog unosa demo vozila.
USE drivedesk_db;

CREATE TABLE IF NOT EXISTS vehicles (
    vehicle_id INT AUTO_INCREMENT PRIMARY KEY,
    make VARCHAR(80) NOT NULL,
    model VARCHAR(80) NOT NULL,
    plate VARCHAR(20) NOT NULL UNIQUE,
    model_year SMALLINT NOT NULL,
    category VARCHAR(16) NOT NULL DEFAULT 'B',
    fuel_transmission VARCHAR(60) NOT NULL DEFAULT 'Dizel · Manuelni',
    instructor_id INT NULL,
    mileage INT NOT NULL DEFAULT 0,
    last_service_mileage INT NOT NULL DEFAULT 0,
    last_service_date DATE NULL,
    last_service_type ENUM('MALI', 'VELIKI') NOT NULL DEFAULT 'MALI',
    registration_expiry DATE NULL,
    technical_inspection_expiry DATE NULL,
    service_status ENUM('AKTIVNO', 'NA_SERVISU') NOT NULL DEFAULT 'AKTIVNO',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_vehicles_instructor FOREIGN KEY (instructor_id)
        REFERENCES instructors(instructor_id) ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

SET @has_last_service_type = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'vehicles'
      AND COLUMN_NAME = 'last_service_type'
);
SET @add_last_service_type = IF(
    @has_last_service_type = 0,
    "ALTER TABLE vehicles ADD COLUMN last_service_type ENUM('MALI', 'VELIKI') NOT NULL DEFAULT 'MALI' AFTER last_service_date",
    'SELECT 1'
);
PREPARE stmt_vehicle_service_type FROM @add_last_service_type;
EXECUTE stmt_vehicle_service_type;
DEALLOCATE PREPARE stmt_vehicle_service_type;

SET @has_category = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'vehicles' AND COLUMN_NAME = 'category');
SET @sql_category = IF(@has_category = 0, "ALTER TABLE vehicles ADD COLUMN category VARCHAR(16) NOT NULL DEFAULT 'B' AFTER model_year", 'SELECT 1');
PREPARE stmt_cat FROM @sql_category; EXECUTE stmt_cat; DEALLOCATE PREPARE stmt_cat;

SET @has_fuel = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'vehicles' AND COLUMN_NAME = 'fuel_transmission');
SET @sql_fuel = IF(@has_fuel = 0, "ALTER TABLE vehicles ADD COLUMN fuel_transmission VARCHAR(60) NOT NULL DEFAULT 'Dizel · Manuelni' AFTER category", 'SELECT 1');
PREPARE stmt_fuel FROM @sql_fuel; EXECUTE stmt_fuel; DEALLOCATE PREPARE stmt_fuel;

SET @has_tech = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'vehicles' AND COLUMN_NAME = 'technical_inspection_expiry');
SET @sql_tech = IF(@has_tech = 0, "ALTER TABLE vehicles ADD COLUMN technical_inspection_expiry DATE NULL AFTER registration_expiry", 'SELECT 1');
PREPARE stmt_tech FROM @sql_tech; EXECUTE stmt_tech; DEALLOCATE PREPARE stmt_tech;

SET @has_status = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'vehicles' AND COLUMN_NAME = 'service_status');
SET @sql_status = IF(@has_status = 0, "ALTER TABLE vehicles ADD COLUMN service_status ENUM('AKTIVNO', 'NA_SERVISU') NOT NULL DEFAULT 'AKTIVNO' AFTER technical_inspection_expiry", 'SELECT 1');
PREPARE stmt_status FROM @sql_status; EXECUTE stmt_status; DEALLOCATE PREPARE stmt_status;
