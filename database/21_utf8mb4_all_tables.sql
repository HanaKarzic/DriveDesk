USE drivedesk_db;

ALTER DATABASE drivedesk_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
SET NAMES utf8mb4 COLLATE utf8mb4_unicode_ci;

DROP PROCEDURE IF EXISTS drivedesk_convert_tables_to_utf8mb4;
DELIMITER $$
CREATE PROCEDURE drivedesk_convert_tables_to_utf8mb4()
BEGIN
    DECLARE finished BOOLEAN DEFAULT FALSE;
    DECLARE table_to_convert VARCHAR(64);
    DECLARE table_cursor CURSOR FOR
        SELECT TABLE_NAME
        FROM INFORMATION_SCHEMA.TABLES
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_TYPE = 'BASE TABLE';
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET finished = TRUE;

    OPEN table_cursor;
    convert_loop: LOOP
        FETCH table_cursor INTO table_to_convert;
        IF finished THEN
            LEAVE convert_loop;
        END IF;
        SET @convert_sql = CONCAT(
            'ALTER TABLE `', REPLACE(table_to_convert, '`', '``'),
            '` CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci'
        );
        PREPARE convert_statement FROM @convert_sql;
        EXECUTE convert_statement;
        DEALLOCATE PREPARE convert_statement;
    END LOOP;
    CLOSE table_cursor;
END$$
DELIMITER ;

CALL drivedesk_convert_tables_to_utf8mb4();
DROP PROCEDURE drivedesk_convert_tables_to_utf8mb4;