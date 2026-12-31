USE drivedesk_db;
SET NAMES utf8mb4;

-- Persist Prvu pomoć as its own exam type and retain scheduled exam records.
SET @exam_type_enum = (
    SELECT COLUMN_TYPE
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'exams'
      AND COLUMN_NAME = 'exam_type'
);
SET @exam_type_migration_sql = IF(
    @exam_type_enum IS NOT NULL AND LOCATE('FIRST_AID', @exam_type_enum) = 0,
    'ALTER TABLE exams MODIFY COLUMN exam_type ENUM(''THEORY'', ''FIRST_AID'', ''PRACTICAL'') NOT NULL',
    'SELECT 1'
);
PREPARE exam_type_migration_statement FROM @exam_type_migration_sql;
EXECUTE exam_type_migration_statement;
DEALLOCATE PREPARE exam_type_migration_statement;

SET @exam_result_enum = (
    SELECT COLUMN_TYPE
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'exams'
      AND COLUMN_NAME = 'result'
);
SET @exam_result_migration_sql = IF(
    @exam_result_enum IS NOT NULL AND LOCATE('SCHEDULED', @exam_result_enum) = 0,
    'ALTER TABLE exams MODIFY COLUMN result ENUM(''PASSED'', ''FAILED'', ''SCHEDULED'') NOT NULL',
    'SELECT 1'
);
PREPARE exam_result_migration_statement FROM @exam_result_migration_sql;
EXECUTE exam_result_migration_statement;
DEALLOCATE PREPARE exam_result_migration_statement;

-- Keep the seeded instructor accounts on the EMPLOYEE role, independent of role IDs.
INSERT INTO users (username, password_hash, role_id, is_active)
SELECT seed.username, 'TEMPORARY_HASH_NOT_FOR_LOGIN', employee_role.role_id, TRUE
FROM (
    SELECT 'amila.cehajic' AS username
    UNION ALL SELECT 'haris.begic'
    UNION ALL SELECT 'lejla.kovacevic'
    UNION ALL SELECT 'jasmin.cengic'
    UNION ALL SELECT 'amina.hadzic'
    UNION ALL SELECT 'kenan.saric'
) AS seed
JOIN roles employee_role ON employee_role.role_name = 'EMPLOYEE'
WHERE NOT EXISTS (
    SELECT 1 FROM users existing_user WHERE existing_user.username = seed.username
);

UPDATE users u
JOIN (
    SELECT 'amila.cehajic' AS username
    UNION ALL SELECT 'haris.begic'
    UNION ALL SELECT 'lejla.kovacevic'
    UNION ALL SELECT 'jasmin.cengic'
    UNION ALL SELECT 'amina.hadzic'
    UNION ALL SELECT 'kenan.saric'
) AS seed ON seed.username = u.username
JOIN roles employee_role ON employee_role.role_name = 'EMPLOYEE'
SET u.role_id = employee_role.role_id,
    u.is_active = TRUE;

UPDATE users u
JOIN instructors i ON i.user_id = u.user_id
JOIN roles employee_role ON employee_role.role_name = 'EMPLOYEE'
SET u.role_id = employee_role.role_id;

INSERT INTO instructors (user_id, first_name, last_name, phone, email)
SELECT u.user_id, seed.first_name, seed.last_name, seed.phone, seed.email
FROM (
    SELECT 'amila.cehajic' AS username, 'Amila' AS first_name, 'Čehajić' AS last_name,
           '061 111 111' AS phone, 'amila.cehajic@drivedesk.demo' AS email
    UNION ALL SELECT 'haris.begic', 'Haris', 'Begić', '061 222 222', 'haris.begic@drivedesk.demo'
    UNION ALL SELECT 'lejla.kovacevic', 'Lejla', 'Kovačević', '061 333 333', 'lejla.kovacevic@drivedesk.demo'
    UNION ALL SELECT 'jasmin.cengic', 'Jasmin', 'Čengić', '061 444 444', 'jasmin.cengic@drivedesk.demo'
    UNION ALL SELECT 'amina.hadzic', 'Amina', 'Hadžić', '061 555 555', 'amina.hadzic@drivedesk.demo'
    UNION ALL SELECT 'kenan.saric', 'Kenan', 'Šarić', '061 666 666', 'kenan.saric@drivedesk.demo'
) AS seed
JOIN users u ON u.username = seed.username
LEFT JOIN instructors existing_instructor ON existing_instructor.user_id = u.user_id
WHERE existing_instructor.instructor_id IS NULL;

INSERT INTO user_profiles (user_id, first_name, last_name, email, phone)
SELECT u.user_id, i.first_name, i.last_name, i.email, i.phone
FROM users u
JOIN instructors i ON i.user_id = u.user_id
WHERE u.username IN (
    'amila.cehajic', 'haris.begic', 'lejla.kovacevic',
    'jasmin.cengic', 'amina.hadzic', 'kenan.saric'
)
ON DUPLICATE KEY UPDATE
    first_name = VALUES(first_name),
    last_name = VALUES(last_name),
    email = VALUES(email),
    phone = VALUES(phone);

-- Move the known synthetic candidates, lessons and document ownership away from Demo Instruktor.
UPDATE candidates c
JOIN (
    SELECT '0000000000001' AS jmbg, 'amila.cehajic' AS username
    UNION ALL SELECT '0000000000002', 'amila.cehajic'
    UNION ALL SELECT '0000000000003', 'haris.begic'
    UNION ALL SELECT '0000000000004', 'haris.begic'
    UNION ALL SELECT '0000000000005', 'lejla.kovacevic'
    UNION ALL SELECT '0000000000006', 'lejla.kovacevic'
    UNION ALL SELECT '0000000000007', 'jasmin.cengic'
    UNION ALL SELECT '0000000000008', 'jasmin.cengic'
    UNION ALL SELECT '0000000000009', 'amina.hadzic'
    UNION ALL SELECT '0000000000010', 'amina.hadzic'
    UNION ALL SELECT '0000000000011', 'kenan.saric'
    UNION ALL SELECT '0000000000012', 'kenan.saric'
) AS seed ON seed.jmbg = c.jmbg
JOIN users u ON u.username = seed.username
JOIN instructors i ON i.user_id = u.user_id
SET c.instructor_id = i.instructor_id;

UPDATE lessons l
JOIN candidates c ON c.candidate_id = l.candidate_id
SET l.instructor_id = c.instructor_id
WHERE c.jmbg IN (
    '0000000000001', '0000000000002', '0000000000003', '0000000000004',
    '0000000000005', '0000000000006', '0000000000007', '0000000000008',
    '0000000000009', '0000000000010', '0000000000011', '0000000000012'
);

UPDATE candidates c
JOIN instructors demo_instructor ON demo_instructor.instructor_id = c.instructor_id
JOIN users demo_user ON demo_user.user_id = demo_instructor.user_id
JOIN users replacement_user ON replacement_user.username = 'amila.cehajic'
JOIN instructors replacement_instructor ON replacement_instructor.user_id = replacement_user.user_id
SET c.instructor_id = replacement_instructor.instructor_id
WHERE demo_user.username = 'demo.instruktor'
   OR (demo_instructor.first_name = 'Demo' AND demo_instructor.last_name = 'Instruktor');

UPDATE lessons l
JOIN instructors demo_instructor ON demo_instructor.instructor_id = l.instructor_id
JOIN users demo_user ON demo_user.user_id = demo_instructor.user_id
JOIN users replacement_user ON replacement_user.username = 'amila.cehajic'
JOIN instructors replacement_instructor ON replacement_instructor.user_id = replacement_user.user_id
SET l.instructor_id = replacement_instructor.instructor_id
WHERE demo_user.username = 'demo.instruktor'
   OR (demo_instructor.first_name = 'Demo' AND demo_instructor.last_name = 'Instruktor');

UPDATE documents d
JOIN instructors demo_instructor ON demo_instructor.instructor_id = d.instructor_id
JOIN users demo_user ON demo_user.user_id = demo_instructor.user_id
JOIN users amila_user ON amila_user.username = 'amila.cehajic'
JOIN instructors amila ON amila.user_id = amila_user.user_id
SET d.instructor_id = amila.instructor_id
WHERE demo_user.username = 'demo.instruktor'
   OR (demo_instructor.first_name = 'Demo' AND demo_instructor.last_name = 'Instruktor');

DELETE demo_instructor, demo_user
FROM instructors demo_instructor
JOIN users demo_user ON demo_user.user_id = demo_instructor.user_id
WHERE demo_user.username = 'demo.instruktor'
   OR (demo_instructor.first_name = 'Demo' AND demo_instructor.last_name = 'Instruktor');

DELETE FROM users WHERE username = 'demo.instruktor';

-- Seed checklist states used by the instructor dashboard; these are sample states, not uploaded files.
INSERT INTO document_types (document_name)
VALUES ('Ljekarsko uvjerenje')
ON DUPLICATE KEY UPDATE document_name = VALUES(document_name);

INSERT INTO candidate_documents (candidate_id, document_type_id, status, submission_date, notes)
SELECT c.candidate_id,
       dt.document_type_id,
       seed.status,
       IF(seed.status = 'SUBMITTED', '2026-12-01', NULL),
       'Demo seed status — provjeriti prije produkcije'
FROM (
    SELECT '0000000000001' AS jmbg, 'SUBMITTED' AS status
    UNION ALL SELECT '0000000000002', 'MISSING'
    UNION ALL SELECT '0000000000003', 'MISSING'
    UNION ALL SELECT '0000000000004', 'SUBMITTED'
    UNION ALL SELECT '0000000000005', 'MISSING'
    UNION ALL SELECT '0000000000006', 'SUBMITTED'
    UNION ALL SELECT '0000000000007', 'MISSING'
    UNION ALL SELECT '0000000000008', 'MISSING'
    UNION ALL SELECT '0000000000009', 'SUBMITTED'
    UNION ALL SELECT '0000000000010', 'MISSING'
    UNION ALL SELECT '0000000000011', 'SUBMITTED'
    UNION ALL SELECT '0000000000012', 'MISSING'
) AS seed
JOIN candidates c ON c.jmbg = seed.jmbg
JOIN document_types dt ON dt.document_name = 'Ljekarsko uvjerenje'
ON DUPLICATE KEY UPDATE
    status = VALUES(status),
    submission_date = VALUES(submission_date),
    notes = VALUES(notes);

-- One vehicle per seeded instructor, unless an instructor already has a vehicle assigned.
INSERT INTO vehicles (
    make, model, plate, model_year, category, fuel_transmission, instructor_id,
    mileage, last_service_mileage, last_service_date, last_service_type,
    registration_expiry, technical_inspection_expiry, service_status
)
SELECT seed.make, seed.model, seed.plate, seed.model_year, 'B', seed.fuel_transmission,
       i.instructor_id, seed.mileage, seed.last_service_mileage, seed.last_service_date,
       'MALI', seed.registration_expiry, seed.technical_inspection_expiry, seed.service_status
FROM (
    SELECT 'amila.cehajic' AS username, 'Volkswagen' AS make, 'Golf 7' AS model,
           'A12-K-345' AS plate, 2020 AS model_year, 'Dizel · Manuelni' AS fuel_transmission,
           142800 AS mileage, 138000 AS last_service_mileage, '2026-09-12' AS last_service_date,
           '2027-01-20' AS registration_expiry, '2027-01-20' AS technical_inspection_expiry,
           'AKTIVNO' AS service_status
    UNION ALL SELECT 'haris.begic', 'Škoda', 'Fabia', 'E45-M-678', 2021, 'Benzin · Manuelni',
           98600, 94000, '2026-10-08', '2027-06-30', '2027-06-30', 'AKTIVNO'
    UNION ALL SELECT 'lejla.kovacevic', 'Opel', 'Corsa', 'T23-A-901', 2019, 'Dizel · Manuelni',
           126400, 121000, '2026-08-21', '2027-03-31', '2027-03-31', 'AKTIVNO'
    UNION ALL SELECT 'jasmin.cengic', 'Renault', 'Clio', 'M67-J-234', 2022, 'Benzin · Manuelni',
           78400, 73100, '2026-11-02', '2027-01-25', '2027-01-25', 'NA_SERVISU'
    UNION ALL SELECT 'amina.hadzic', 'Peugeot', '208', 'K89-A-567', 2023, 'Benzin · Manuelni',
           45200, 41000, '2026-10-25', '2027-09-10', '2027-09-10', 'AKTIVNO'
    UNION ALL SELECT 'kenan.saric', 'Volkswagen', 'Polo', 'J34-S-890', 2020, 'Dizel · Manuelni',
           110500, 105000, '2026-09-30', '2027-10-25', '2027-10-25', 'AKTIVNO'
) AS seed
JOIN users u ON u.username = seed.username
JOIN instructors i ON i.user_id = u.user_id
WHERE NOT EXISTS (
    SELECT 1 FROM vehicles assigned_vehicle WHERE assigned_vehicle.instructor_id = i.instructor_id
)
AND NOT EXISTS (
    SELECT 1 FROM vehicles existing_plate WHERE existing_plate.plate = seed.plate
);

-- Current-day and January driving lessons, linked to each candidate's current instructor/category.
INSERT INTO lessons (candidate_id, instructor_id, category_id, lesson_date, lesson_type, lesson_status)
SELECT c.candidate_id, c.instructor_id, cat.category_id, seed.lesson_date, 'PRACTICAL', 'SCHEDULED'
FROM (
    SELECT '0000000000001' AS jmbg, 'B' AS category_code, '2026-12-31 14:00:00' AS lesson_date
    UNION ALL SELECT '0000000000003', 'C', '2026-12-31 14:30:00'
    UNION ALL SELECT '0000000000005', 'B', '2026-12-31 15:00:00'
    UNION ALL SELECT '0000000000007', 'B', '2026-12-31 15:30:00'
    UNION ALL SELECT '0000000000009', 'B', '2026-12-31 16:00:00'
    UNION ALL SELECT '0000000000012', 'A', '2026-12-31 16:30:00'
    UNION ALL SELECT '0000000000002', 'B', '2027-01-01 10:00:00'
    UNION ALL SELECT '0000000000004', 'B', '2027-01-02 09:00:00'
    UNION ALL SELECT '0000000000006', 'B', '2027-01-03 10:00:00'
    UNION ALL SELECT '0000000000010', 'B', '2027-01-05 11:00:00'
    UNION ALL SELECT '0000000000012', 'A', '2027-01-07 12:00:00'
    UNION ALL SELECT '0000000000001', 'B', '2027-01-08 09:00:00'
    UNION ALL SELECT '0000000000003', 'C', '2027-01-09 10:00:00'
    UNION ALL SELECT '0000000000005', 'B', '2027-01-12 11:00:00'
    UNION ALL SELECT '0000000000007', 'B', '2027-01-14 13:00:00'
) AS seed
JOIN candidates c ON c.jmbg = seed.jmbg
JOIN categories cat ON cat.category_code = seed.category_code
JOIN candidate_categories cc ON cc.candidate_id = c.candidate_id AND cc.category_id = cat.category_id
WHERE NOT EXISTS (
    SELECT 1 FROM lessons existing_lesson
    WHERE existing_lesson.candidate_id = c.candidate_id
      AND existing_lesson.lesson_date = seed.lesson_date
);

-- First Aid outcomes plus upcoming theory/practical exam appointments for the seeded candidates.
INSERT INTO exams (candidate_id, category_id, exam_type, exam_date, result, score)
SELECT c.candidate_id, cat.category_id, seed.exam_type, seed.exam_date, seed.result, seed.score
FROM (
    SELECT '0000000000001' AS jmbg, 'B' AS category_code, 'FIRST_AID' AS exam_type,
           '2026-12-08 09:00:00' AS exam_date, 'PASSED' AS result, 91.00 AS score
    UNION ALL SELECT '0000000000002', 'B', 'FIRST_AID', '2026-12-10 10:00:00', 'FAILED', 43.00
    UNION ALL SELECT '0000000000004', 'B', 'FIRST_AID', '2026-12-12 09:30:00', 'PASSED', 88.00
    UNION ALL SELECT '0000000000005', 'B', 'FIRST_AID', '2026-12-16 11:00:00', 'FAILED', 49.00
    UNION ALL SELECT '0000000000006', 'B', 'FIRST_AID', '2026-12-19 10:00:00', 'PASSED', 95.00
    UNION ALL SELECT '0000000000007', 'B', 'FIRST_AID', '2026-12-23 09:00:00', 'PASSED', 84.00
    UNION ALL SELECT '0000000000009', 'B', 'FIRST_AID', '2026-12-28 11:00:00', 'PASSED', 90.00
    UNION ALL SELECT '0000000000012', 'A', 'FIRST_AID', '2027-01-06 10:00:00', 'SCHEDULED', NULL
    UNION ALL SELECT '0000000000001', 'B', 'THEORY', '2026-12-31 17:00:00', 'SCHEDULED', NULL
    UNION ALL SELECT '0000000000003', 'C', 'PRACTICAL', '2027-01-01 09:00:00', 'SCHEDULED', NULL
    UNION ALL SELECT '0000000000005', 'B', 'THEORY', '2027-01-02 10:00:00', 'SCHEDULED', NULL
    UNION ALL SELECT '0000000000007', 'B', 'PRACTICAL', '2027-01-03 11:00:00', 'SCHEDULED', NULL
    UNION ALL SELECT '0000000000009', 'B', 'THEORY', '2027-01-05 09:30:00', 'SCHEDULED', NULL
    UNION ALL SELECT '0000000000012', 'A', 'PRACTICAL', '2027-01-07 10:00:00', 'SCHEDULED', NULL
    UNION ALL SELECT '0000000000002', 'B', 'PRACTICAL', '2027-01-10 11:00:00', 'SCHEDULED', NULL
    UNION ALL SELECT '0000000000004', 'B', 'THEORY', '2027-01-12 09:00:00', 'SCHEDULED', NULL
    UNION ALL SELECT '0000000000006', 'B', 'PRACTICAL', '2027-01-15 14:00:00', 'SCHEDULED', NULL
    UNION ALL SELECT '0000000000010', 'B', 'THEORY', '2027-01-18 09:00:00', 'SCHEDULED', NULL
) AS seed
JOIN candidates c ON c.jmbg = seed.jmbg
JOIN categories cat ON cat.category_code = seed.category_code
JOIN candidate_categories cc ON cc.candidate_id = c.candidate_id AND cc.category_id = cat.category_id
WHERE NOT EXISTS (
    SELECT 1 FROM exams existing_exam
    WHERE existing_exam.candidate_id = c.candidate_id
      AND existing_exam.category_id = cat.category_id
      AND existing_exam.exam_type = seed.exam_type
      AND existing_exam.exam_date = seed.exam_date
);