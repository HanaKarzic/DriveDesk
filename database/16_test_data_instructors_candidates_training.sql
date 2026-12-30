-- =========================================================
-- DD 36: Kreiranje i dopuna testnih podataka za testiranje aplikacije
-- DD-133: Kreirati 4 nova instruktorska korisnička računa u bazi podataka
-- DD-134: Svakom instruktoru dodijeliti po 5 testnih kandidata
-- DD-135: Dopuna podataka o teorijskoj i praktičnoj obuci kandidata
-- =========================================================

USE drivedesk_db;

-- Sigurno dodavanje kolona theory_status i driving_status u tabelu candidates ako ne postoje
SET @col_theory = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'candidates'
      AND COLUMN_NAME = 'theory_status'
);
SET @sql_theory = IF(
    @col_theory = 0,
    "ALTER TABLE candidates ADD COLUMN theory_status ENUM('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED') NOT NULL DEFAULT 'IN_PROGRESS' AFTER training_status",
    'SELECT 1'
);
PREPARE stmt_theory FROM @sql_theory;
EXECUTE stmt_theory;
DEALLOCATE PREPARE stmt_theory;

SET @col_driving = (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'candidates'
      AND COLUMN_NAME = 'driving_status'
);
SET @sql_driving = IF(
    @col_driving = 0,
    "ALTER TABLE candidates ADD COLUMN driving_status ENUM('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED') NOT NULL DEFAULT 'NOT_STARTED' AFTER theory_status",
    'SELECT 1'
);
PREPARE stmt_driving FROM @sql_driving;
EXECUTE stmt_driving;
DEALLOCATE PREPARE stmt_driving;

-- ---------------------------------------------------------
-- DD-133: 4 nova instruktorska korisnička računa (uloga EMPLOYEE)
-- ---------------------------------------------------------
INSERT INTO users (username, password_hash, role_id, is_active)
SELECT seed.username, 'TEMPORARY_HASH_NOT_FOR_LOGIN', r.role_id, TRUE
FROM (
    SELECT 'emir.kovacevic' AS username
    UNION ALL SELECT 'nejra.halilovic'
    UNION ALL SELECT 'tarik.mujkic'
    UNION ALL SELECT 'selma.delalic'
) AS seed
JOIN roles r ON r.role_name = 'EMPLOYEE'
WHERE NOT EXISTS (
    SELECT 1 FROM users u WHERE u.username = seed.username
);

INSERT INTO instructors (user_id, first_name, last_name, phone, email)
SELECT u.user_id, seed.first_name, seed.last_name, seed.phone, seed.email
FROM (
    SELECT 'emir.kovacevic' AS username, 'Emir' AS first_name, 'Kovačević' AS last_name, '061 333 444' AS phone, 'emir.kovacevic@drivedesk.demo' AS email
    UNION ALL SELECT 'nejra.halilovic', 'Nejra', 'Halilović', '061 444 555', 'nejra.halilovic@drivedesk.demo'
    UNION ALL SELECT 'tarik.mujkic', 'Tarik', 'Mujkić', '061 555 666', 'tarik.mujkic@drivedesk.demo'
    UNION ALL SELECT 'selma.delalic', 'Selma', 'Delalić', '061 666 777', 'selma.delalic@drivedesk.demo'
) AS seed
JOIN users u ON u.username = seed.username
WHERE NOT EXISTS (
    SELECT 1 FROM instructors i WHERE i.user_id = u.user_id
);

-- ---------------------------------------------------------
-- DD-134: Po 5 testnih kandidata za svakog novog instruktora (+1 za amila.cehajic)
-- ---------------------------------------------------------
INSERT INTO candidates (
    instructor_id,
    first_name,
    last_name,
    jmbg,
    date_of_birth,
    address,
    phone,
    email,
    training_status,
    theory_status,
    driving_status,
    total_price
)
SELECT
    i.instructor_id,
    seed.first_name,
    seed.last_name,
    seed.jmbg,
    seed.date_of_birth,
    seed.address,
    seed.phone,
    seed.email,
    seed.training_status,
    seed.theory_status,
    seed.driving_status,
    seed.total_price
FROM (
    -- Dodatni kandidat za amila.cehajic
    SELECT '0000000000013' AS jmbg, 'Haris' AS first_name, 'Hodžić' AS last_name, '2004-06-15' AS date_of_birth, 'Kakanj' AS address, '0600000013' AS phone, 'haris.hodzic@example.com' AS email, 'ACTIVE' AS training_status, 'COMPLETED' AS theory_status, 'IN_PROGRESS' AS driving_status, 1400.00 AS total_price, 'amila.cehajic' AS instructor_username

    -- 5 kandidata za emir.kovacevic
    UNION ALL SELECT '0000000000014', 'Kenan', 'Alagić', '2003-04-12', 'Zenica', '0600000014', 'kenan.alagic@example.com', 'ACTIVE', 'COMPLETED', 'IN_PROGRESS', 1400.00, 'emir.kovacevic'
    UNION ALL SELECT '0000000000015', 'Amina', 'Zukić', '2004-09-22', 'Kakanj', '0600000015', 'amina.zukic@example.com', 'ACTIVE', 'COMPLETED', 'IN_PROGRESS', 1450.00, 'emir.kovacevic'
    UNION ALL SELECT '0000000000016', 'Nedim', 'Bešić', '2001-11-08', 'Visoko', '0600000016', 'nedim.besic@example.com', 'ACTIVE', 'IN_PROGRESS', 'NOT_STARTED', 1800.00, 'emir.kovacevic'
    UNION ALL SELECT '0000000000017', 'Lamija', 'Spahić', '2003-01-19', 'Zenica', '0600000017', 'lamija.spahic@example.com', 'COMPLETED', 'COMPLETED', 'COMPLETED', 1400.00, 'emir.kovacevic'
    UNION ALL SELECT '0000000000018', 'Mirza', 'Kurtović', '2002-07-04', 'Kakanj', '0600000018', 'mirza.kurtovic@example.com', 'ACTIVE', 'COMPLETED', 'IN_PROGRESS', 2100.00, 'emir.kovacevic'

    -- 5 kandidata za nejra.halilovic
    UNION ALL SELECT '0000000000019', 'Merima', 'Džafić', '2004-03-14', 'Kakanj', '0600000019', 'merima.dzafic@example.com', 'ACTIVE', 'COMPLETED', 'IN_PROGRESS', 1400.00, 'nejra.halilovic'
    UNION ALL SELECT '0000000000020', 'Aldin', 'Šehić', '2002-08-29', 'Breza', '0600000020', 'aldin.sehic@example.com', 'ACTIVE', 'COMPLETED', 'IN_PROGRESS', 1150.00, 'nejra.halilovic'
    UNION ALL SELECT '0000000000021', 'Berina', 'Imamović', '2005-02-09', 'Visoko', '0600000021', 'berina.imamovic@example.com', 'ACTIVE', 'IN_PROGRESS', 'NOT_STARTED', 1400.00, 'nejra.halilovic'
    UNION ALL SELECT '0000000000022', 'Benjamin', 'Salihović', '2003-10-17', 'Zenica', '0600000022', 'benjamin.salihovic@example.com', 'COMPLETED', 'COMPLETED', 'COMPLETED', 1750.00, 'nejra.halilovic'
    UNION ALL SELECT '0000000000023', 'Emina', 'Hasanović', '2004-12-01', 'Kakanj', '0600000023', 'emina.hasanovic@example.com', 'ACTIVE', 'IN_PROGRESS', 'IN_PROGRESS', 1450.00, 'nejra.halilovic'

    -- 5 kandidata za tarik.mujkic
    UNION ALL SELECT '0000000000024', 'Eldar', 'Osmanović', '2000-05-23', 'Zenica', '0600000024', 'eldar.osmanovic@example.com', 'ACTIVE', 'COMPLETED', 'IN_PROGRESS', 1800.00, 'tarik.mujkic'
    UNION ALL SELECT '0000000000025', 'Dženita', 'Jahić', '2004-06-11', 'Kakanj', '0600000025', 'dzenita.jahic@example.com', 'ACTIVE', 'COMPLETED', 'IN_PROGRESS', 1400.00, 'tarik.mujkic'
    UNION ALL SELECT '0000000000026', 'Rijad', 'Mehmedović', '1999-09-30', 'Visoko', '0600000026', 'rijad.mehmedovic@example.com', 'ACTIVE', 'IN_PROGRESS', 'NOT_STARTED', 2200.00, 'tarik.mujkic'
    UNION ALL SELECT '0000000000027', 'Selma', 'Čaušević', '2003-11-14', 'Breza', '0600000027', 'selma.causevic@example.com', 'COMPLETED', 'COMPLETED', 'COMPLETED', 1400.00, 'tarik.mujkic'
    UNION ALL SELECT '0000000000028', 'Amar', 'Husić', '2005-01-07', 'Kakanj', '0600000028', 'amar.husic@example.com', 'ACTIVE', 'IN_PROGRESS', 'IN_PROGRESS', 1450.00, 'tarik.mujkic'

    -- 5 kandidata za selma.delalic
    UNION ALL SELECT '0000000000029', 'Iman', 'Softić', '2004-04-28', 'Kakanj', '0600000029', 'iman.softic@example.com', 'ACTIVE', 'COMPLETED', 'IN_PROGRESS', 1400.00, 'selma.delalic'
    UNION ALL SELECT '0000000000030', 'Vedad', 'Brkić', '2003-07-16', 'Zenica', '0600000030', 'vedad.brkic@example.com', 'ACTIVE', 'COMPLETED', 'IN_PROGRESS', 1450.00, 'selma.delalic'
    UNION ALL SELECT '0000000000031', 'Zerina', 'Kadić', '2005-08-03', 'Visoko', '0600000031', 'zerina.kadic@example.com', 'ACTIVE', 'IN_PROGRESS', 'NOT_STARTED', 1400.00, 'selma.delalic'
    UNION ALL SELECT '0000000000032', 'Dino', 'Fazlić', '2002-12-20', 'Kakanj', '0600000032', 'dino.fazlic@example.com', 'COMPLETED', 'COMPLETED', 'COMPLETED', 1400.00, 'selma.delalic'
    UNION ALL SELECT '0000000000033', 'Naida', 'Selimović', '2004-10-10', 'Breza', '0600000033', 'naida.selimovic@example.com', 'ACTIVE', 'IN_PROGRESS', 'IN_PROGRESS', 1450.00, 'selma.delalic'
) AS seed
JOIN users u ON u.username = seed.instructor_username
JOIN instructors i ON i.user_id = u.user_id
WHERE NOT EXISTS (
    SELECT 1 FROM candidates c WHERE c.jmbg = seed.jmbg
);

INSERT INTO candidate_categories (candidate_id, category_id, enrollment_date, status)
SELECT c.candidate_id, cat.category_id, seed.enrollment_date, seed.cat_status
FROM (
    SELECT '0000000000013' AS jmbg, 'B' AS category_code, '2026-11-20' AS enrollment_date, 'ACTIVE' AS cat_status
    UNION ALL SELECT '0000000000014', 'B', '2026-10-15', 'ACTIVE'
    UNION ALL SELECT '0000000000015', 'B', '2026-10-18', 'ACTIVE'
    UNION ALL SELECT '0000000000016', 'C', '2026-11-22', 'ACTIVE'
    UNION ALL SELECT '0000000000017', 'B', '2026-09-20', 'COMPLETED'
    UNION ALL SELECT '0000000000018', 'B', '2026-10-25', 'ACTIVE'
    UNION ALL SELECT '0000000000018', 'C', '2026-10-25', 'ACTIVE'
    UNION ALL SELECT '0000000000019', 'B', '2026-10-20', 'ACTIVE'
    UNION ALL SELECT '0000000000020', 'A', '2026-10-24', 'ACTIVE'
    UNION ALL SELECT '0000000000021', 'B', '2026-11-25', 'ACTIVE'
    UNION ALL SELECT '0000000000022', 'A', '2026-09-18', 'COMPLETED'
    UNION ALL SELECT '0000000000022', 'B', '2026-09-18', 'COMPLETED'
    UNION ALL SELECT '0000000000023', 'B', '2026-11-08', 'ACTIVE'
    UNION ALL SELECT '0000000000024', 'C', '2026-10-19', 'ACTIVE'
    UNION ALL SELECT '0000000000025', 'B', '2026-10-28', 'ACTIVE'
    UNION ALL SELECT '0000000000026', 'D', '2026-11-26', 'ACTIVE'
    UNION ALL SELECT '0000000000027', 'B', '2026-09-25', 'COMPLETED'
    UNION ALL SELECT '0000000000028', 'B', '2026-11-11', 'ACTIVE'
    UNION ALL SELECT '0000000000029', 'B', '2026-10-21', 'ACTIVE'
    UNION ALL SELECT '0000000000030', 'B', '2026-10-29', 'ACTIVE'
    UNION ALL SELECT '0000000000031', 'B', '2026-11-27', 'ACTIVE'
    UNION ALL SELECT '0000000000032', 'B', '2026-09-28', 'COMPLETED'
    UNION ALL SELECT '0000000000033', 'B', '2026-11-12', 'ACTIVE'
) AS seed
JOIN candidates c ON c.jmbg = seed.jmbg
JOIN categories cat ON cat.category_code = seed.category_code
WHERE NOT EXISTS (
    SELECT 1 FROM candidate_categories cc
    WHERE cc.candidate_id = c.candidate_id AND cc.category_id = cat.category_id
);

-- ---------------------------------------------------------
-- DD-135: Dopuna teorijskih i praktičnih časova, uplata, ispita i dokumentacije
-- ---------------------------------------------------------
INSERT INTO lessons (candidate_id, instructor_id, category_id, lesson_date, lesson_type, lesson_status)
SELECT c.candidate_id, c.instructor_id, cat.category_id, seed.lesson_date, seed.lesson_type, seed.lesson_status
FROM (
    SELECT '0000000000013' AS jmbg, 'B' AS category_code, '2026-12-03 09:00:00' AS lesson_date, 'THEORY' AS lesson_type, 'COMPLETED' AS lesson_status
    UNION ALL SELECT '0000000000013', 'B', '2026-12-16 14:00:00', 'PRACTICAL', 'SCHEDULED'
    UNION ALL SELECT '0000000000014', 'B', '2026-11-15 09:00:00', 'THEORY', 'COMPLETED'
    UNION ALL SELECT '0000000000014', 'B', '2026-12-04 10:00:00', 'PRACTICAL', 'COMPLETED'
    UNION ALL SELECT '0000000000014', 'B', '2026-12-16 09:30:00', 'PRACTICAL', 'SCHEDULED'
    UNION ALL SELECT '0000000000015', 'B', '2026-11-16 09:00:00', 'THEORY', 'COMPLETED'
    UNION ALL SELECT '0000000000015', 'B', '2026-12-16 11:30:00', 'PRACTICAL', 'SCHEDULED'
    UNION ALL SELECT '0000000000016', 'C', '2026-12-10 17:00:00', 'THEORY', 'COMPLETED'
    UNION ALL SELECT '0000000000016', 'C', '2026-12-18 17:00:00', 'THEORY', 'SCHEDULED'
    UNION ALL SELECT '0000000000017', 'B', '2026-10-18 10:00:00', 'PRACTICAL', 'COMPLETED'
    UNION ALL SELECT '0000000000018', 'C', '2026-12-05 13:00:00', 'PRACTICAL', 'COMPLETED'
    UNION ALL SELECT '0000000000019', 'B', '2026-11-19 09:00:00', 'THEORY', 'COMPLETED'
    UNION ALL SELECT '0000000000019', 'B', '2026-12-16 10:00:00', 'PRACTICAL', 'SCHEDULED'
    UNION ALL SELECT '0000000000020', 'A', '2026-12-02 12:00:00', 'PRACTICAL', 'COMPLETED'
    UNION ALL SELECT '0000000000021', 'B', '2026-12-12 17:00:00', 'THEORY', 'COMPLETED'
    UNION ALL SELECT '0000000000022', 'B', '2026-10-28 11:00:00', 'PRACTICAL', 'COMPLETED'
    UNION ALL SELECT '0000000000023', 'B', '2026-12-16 15:00:00', 'PRACTICAL', 'SCHEDULED'
    UNION ALL SELECT '0000000000024', 'C', '2026-11-20 09:00:00', 'THEORY', 'COMPLETED'
    UNION ALL SELECT '0000000000024', 'C', '2026-12-16 08:30:00', 'PRACTICAL', 'SCHEDULED'
    UNION ALL SELECT '0000000000025', 'B', '2026-12-06 10:00:00', 'PRACTICAL', 'COMPLETED'
    UNION ALL SELECT '0000000000026', 'D', '2026-12-14 17:00:00', 'THEORY', 'COMPLETED'
    UNION ALL SELECT '0000000000027', 'B', '2026-10-30 14:00:00', 'PRACTICAL', 'COMPLETED'
    UNION ALL SELECT '0000000000028', 'B', '2026-12-16 13:00:00', 'PRACTICAL', 'SCHEDULED'
    UNION ALL SELECT '0000000000029', 'B', '2026-11-21 09:00:00', 'THEORY', 'COMPLETED'
    UNION ALL SELECT '0000000000029', 'B', '2026-12-16 10:30:00', 'PRACTICAL', 'SCHEDULED'
    UNION ALL SELECT '0000000000030', 'B', '2026-12-07 11:00:00', 'PRACTICAL', 'COMPLETED'
    UNION ALL SELECT '0000000000031', 'B', '2026-12-13 17:00:00', 'THEORY', 'COMPLETED'
    UNION ALL SELECT '0000000000032', 'B', '2026-11-01 12:00:00', 'PRACTICAL', 'COMPLETED'
    UNION ALL SELECT '0000000000033', 'B', '2026-12-16 16:00:00', 'PRACTICAL', 'SCHEDULED'
) AS seed
JOIN candidates c ON c.jmbg = seed.jmbg
JOIN categories cat ON cat.category_code = seed.category_code
WHERE NOT EXISTS (
    SELECT 1 FROM lessons l
    WHERE l.candidate_id = c.candidate_id AND l.lesson_date = seed.lesson_date
);

INSERT INTO payments (candidate_id, amount, payment_date, description)
SELECT c.candidate_id, seed.amount, seed.payment_date, seed.description
FROM (
    SELECT '0000000000013' AS jmbg, 500.00 AS amount, '2026-11-22 10:00:00' AS payment_date, '[Gotovina] Prva rata' AS description
    UNION ALL SELECT '0000000000014', 700.00, '2026-10-20 11:00:00', '[Žiralno] Prva rata'
    UNION ALL SELECT '0000000000014', 400.00, '2026-12-05 11:00:00', '[Gotovina] Druga rata'
    UNION ALL SELECT '0000000000015', 600.00, '2026-11-10 12:00:00', '[Kartica] Prva rata'
    UNION ALL SELECT '0000000000017', 1400.00, '2026-10-05 09:30:00', '[Žiralno] Cjelokupna uplata'
    UNION ALL SELECT '0000000000018', 1100.00, '2026-11-18 14:00:00', '[Gotovina] Prva rata B+C'
    UNION ALL SELECT '0000000000019', 700.00, '2026-10-25 10:00:00', '[Gotovina] Prva rata'
    UNION ALL SELECT '0000000000020', 650.00, '2026-11-14 15:00:00', '[Kartica] Prva rata'
    UNION ALL SELECT '0000000000022', 1750.00, '2026-10-02 10:30:00', '[Žiralno] Cjelokupna uplata'
    UNION ALL SELECT '0000000000024', 900.00, '2026-11-01 11:00:00', '[Žiralno] Prva rata C'
    UNION ALL SELECT '0000000000025', 500.00, '2026-12-03 12:00:00', '[Gotovina] Prva rata'
    UNION ALL SELECT '0000000000027', 1400.00, '2026-10-12 09:00:00', '[Žiralno] Cjelokupna uplata'
    UNION ALL SELECT '0000000000029', 600.00, '2026-11-04 13:00:00', '[Gotovina] Prva rata'
    UNION ALL SELECT '0000000000030', 800.00, '2026-12-08 10:15:00', '[Kartica] Prva rata'
    UNION ALL SELECT '0000000000032', 1400.00, '2026-10-15 11:00:00', '[Žiralno] Cjelokupna uplata'
) AS seed
JOIN candidates c ON c.jmbg = seed.jmbg
WHERE NOT EXISTS (
    SELECT 1 FROM payments p
    WHERE p.candidate_id = c.candidate_id AND p.payment_date = seed.payment_date
);

INSERT INTO exams (candidate_id, category_id, exam_type, exam_date, result, score)
SELECT c.candidate_id, cat.category_id, seed.exam_type, seed.exam_date, seed.result, seed.score
FROM (
    SELECT '0000000000013' AS jmbg, 'B' AS category_code, 'THEORY' AS exam_type, '2026-12-06 09:00:00' AS exam_date, 'PASSED' AS result, 86.00 AS score
    UNION ALL SELECT '0000000000014', 'B', 'THEORY', '2026-11-28 09:00:00', 'PASSED', 92.00
    UNION ALL SELECT '0000000000014', 'B', 'PRACTICAL', '2026-12-19 10:00:00', 'SCHEDULED', NULL
    UNION ALL SELECT '0000000000017', 'B', 'PRACTICAL', '2026-11-21 11:00:00', 'PASSED', 88.00
    UNION ALL SELECT '0000000000019', 'B', 'THEORY', '2026-11-29 09:00:00', 'PASSED', 90.00
    UNION ALL SELECT '0000000000019', 'B', 'PRACTICAL', '2026-12-19 11:00:00', 'SCHEDULED', NULL
    UNION ALL SELECT '0000000000022', 'B', 'PRACTICAL', '2026-11-21 10:00:00', 'PASSED', 95.00
    UNION ALL SELECT '0000000000024', 'C', 'THEORY', '2026-12-01 09:00:00', 'PASSED', 85.00
    UNION ALL SELECT '0000000000024', 'C', 'PRACTICAL', '2026-12-19 12:00:00', 'SCHEDULED', NULL
    UNION ALL SELECT '0000000000027', 'B', 'PRACTICAL', '2026-11-21 09:30:00', 'PASSED', 91.00
    UNION ALL SELECT '0000000000029', 'B', 'THEORY', '2026-12-02 09:00:00', 'PASSED', 89.00
    UNION ALL SELECT '0000000000029', 'B', 'PRACTICAL', '2026-12-19 13:00:00', 'SCHEDULED', NULL
    UNION ALL SELECT '0000000000032', 'B', 'PRACTICAL', '2026-11-28 11:00:00', 'PASSED', 93.00
) AS seed
JOIN candidates c ON c.jmbg = seed.jmbg
JOIN categories cat ON cat.category_code = seed.category_code
WHERE NOT EXISTS (
    SELECT 1 FROM exams e
    WHERE e.candidate_id = c.candidate_id AND e.exam_date = seed.exam_date
);

-- Popunjavanje evidencije dokumentacije za sve kandidate (uključujući nove)
INSERT INTO candidate_documents (candidate_id, document_type_id, status, submission_date)
SELECT
    c.candidate_id,
    dt.document_type_id,
    CASE
        WHEN c.training_status = 'COMPLETED' THEN 'SUBMITTED'
        WHEN MOD(c.candidate_id + dt.document_type_id, 4) = 0 THEN 'MISSING'
        ELSE 'SUBMITTED'
    END,
    CASE
        WHEN c.training_status = 'COMPLETED' THEN '2026-11-25'
        WHEN MOD(c.candidate_id + dt.document_type_id, 4) = 0 THEN NULL
        ELSE '2026-11-20'
    END
FROM candidates c
CROSS JOIN document_types dt
WHERE NOT EXISTS (
    SELECT 1 FROM candidate_documents cd
    WHERE cd.candidate_id = c.candidate_id
      AND cd.document_type_id = dt.document_type_id
);

-- Automatske obavijesti za nove instruktore o dodijeljenim testnim kandidatima
INSERT INTO notifications (
    recipient_user_id,
    sender_user_id,
    candidate_id,
    notification_type,
    title,
    message,
    is_read,
    read_at,
    created_at
)
SELECT
    u.user_id,
    adm.user_id,
    c.candidate_id,
    'CANDIDATE_ASSIGNED',
    'Dodijeljen Vam je novi kandidat',
    CONCAT('Administrator Marko Horvat Vam je dodijelio kandidata ', c.first_name, ' ', c.last_name, ' (JMBG: ', c.jmbg, ').'),
    FALSE,
    NULL,
    '2026-12-16 08:25:00'
FROM candidates c
JOIN instructors i ON i.instructor_id = c.instructor_id
JOIN users u ON u.user_id = i.user_id
LEFT JOIN users adm ON adm.username = 'admin'
WHERE u.username IN ('emir.kovacevic', 'nejra.halilovic', 'tarik.mujkic', 'selma.delalic')
  AND c.jmbg IN ('0000000000014', '0000000000019', '0000000000024', '0000000000029')
  AND NOT EXISTS (
      SELECT 1 FROM notifications n
      WHERE n.recipient_user_id = u.user_id
        AND n.candidate_id = c.candidate_id
        AND n.notification_type = 'CANDIDATE_ASSIGNED'
  );
