USE drivedesk_db;
SET NAMES utf8mb4;

-- Demo fixtures only: identifiers are intentionally invalid JMBG values.
-- The script fills Amila to 24 candidates and the other seeded instructors to 8,
-- without replacing existing candidate records.
-- Run after the instructor, category, document, and core demo-data seed scripts.
DROP TEMPORARY TABLE IF EXISTS tmp_candidate_distribution_seed;
CREATE TEMPORARY TABLE tmp_candidate_distribution_seed (
    instructor_username VARCHAR(50) NOT NULL,
    seed_slot INT NOT NULL,
    jmbg VARCHAR(13) NOT NULL,
    first_name VARCHAR(50) NOT NULL,
    last_name VARCHAR(50) NOT NULL,
    date_of_birth DATE NOT NULL,
    address VARCHAR(255) NOT NULL,
    category_code VARCHAR(10) NOT NULL,
    training_status ENUM('ACTIVE', 'COMPLETED', 'DROPPED') NOT NULL,
    total_price DECIMAL(10,2) NOT NULL,
    PRIMARY KEY (instructor_username, seed_slot),
    UNIQUE KEY uq_tmp_candidate_jmbg (jmbg)
) ENGINE=InnoDB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

INSERT INTO tmp_candidate_distribution_seed
(instructor_username, seed_slot, jmbg, first_name, last_name, date_of_birth, address, category_code, training_status, total_price)
VALUES
('amila.cehajic', 1, '0000000000101', 'Amina', 'Džafić', '2003-04-12', 'Kakanj', 'B', 'ACTIVE', 1650.00),
('amila.cehajic', 2, '0000000000102', 'Haris', 'Šehić', '2002-09-21', 'Visoko', 'C', 'ACTIVE', 2100.00),
('amila.cehajic', 3, '0000000000103', 'Lejla', 'Muminović', '2004-02-08', 'Breza', 'B', 'ACTIVE', 1500.00),
('amila.cehajic', 4, '0000000000104', 'Adis', 'Kadić', '2001-11-17', 'Zenica', 'D', 'ACTIVE', 2350.00),
('amila.cehajic', 5, '0000000000105', 'Nejra', 'Đulić', '2005-06-03', 'Kakanj', 'A', 'ACTIVE', 1450.00),
('amila.cehajic', 6, '0000000000106', 'Tarik', 'Bećirović', '2003-12-26', 'Visoko', 'B', 'ACTIVE', 1750.00),
('amila.cehajic', 7, '0000000000107', 'Selma', 'Ramić', '2000-08-14', 'Sarajevo', 'C', 'COMPLETED', 2150.00),
('amila.cehajic', 8, '0000000000108', 'Harun', 'Čolak', '2002-05-30', 'Breza', 'B', 'ACTIVE', 1600.00),
('amila.cehajic', 9, '0000000000109', 'Emina', 'Delić', '2004-10-19', 'Kakanj', 'B', 'ACTIVE', 1550.00),
('amila.cehajic', 10, '0000000000110', 'Damir', 'Omerović', '1999-03-07', 'Zenica', 'D', 'ACTIVE', 2400.00),
('amila.cehajic', 11, '0000000000111', 'Ajla', 'Šabić', '2005-01-25', 'Visoko', 'B', 'DROPPED', 1300.00),
('amila.cehajic', 12, '0000000000112', 'Kerim', 'Hadžić', '2001-07-11', 'Sarajevo', 'C', 'ACTIVE', 2200.00),
('amila.cehajic', 13, '0000000000113', 'Lamija', 'Kovačević', '2003-06-18', 'Kakanj', 'B', 'ACTIVE', 1700.00),
('amila.cehajic', 14, '0000000000114', 'Adnan', 'Bašić', '2002-01-09', 'Breza', 'C', 'ACTIVE', 2050.00),
('amila.cehajic', 15, '0000000000115', 'Amina', 'Đonko', '2004-11-02', 'Visoko', 'B', 'ACTIVE', 1600.00),
('amila.cehajic', 16, '0000000000116', 'Faris', 'Čengić', '1998-12-05', 'Zenica', 'D', 'COMPLETED', 2300.00),
('amila.cehajic', 17, '0000000000117', 'Irma', 'Smajić', '2005-08-23', 'Kakanj', 'A', 'ACTIVE', 1400.00),
('amila.cehajic', 18, '0000000000118', 'Mirza', 'Husić', '2001-02-14', 'Sarajevo', 'B', 'ACTIVE', 1750.00),
('amila.cehajic', 19, '0000000000119', 'Nejla', 'Šarić', '2003-09-06', 'Visoko', 'C', 'ACTIVE', 2150.00),
('amila.cehajic', 20, '0000000000120', 'Amar', 'Begić', '2000-04-28', 'Breza', 'B', 'ACTIVE', 1650.00),
('amila.cehajic', 21, '0000000000121', 'Ena', 'Karić', '2004-07-15', 'Kakanj', 'D', 'ACTIVE', 2250.00),
('amila.cehajic', 22, '0000000000122', 'Dženan', 'Jusić', '2002-10-31', 'Zenica', 'B', 'ACTIVE', 1800.00),
('haris.begic', 1, '0000000000201', 'Selma', 'Mehić', '2003-02-19', 'Visoko', 'B', 'ACTIVE', 1600.00),
('haris.begic', 2, '0000000000202', 'Nermin', 'Delić', '2001-06-27', 'Kakanj', 'C', 'ACTIVE', 2100.00),
('haris.begic', 3, '0000000000203', 'Alma', 'Kapić', '2004-09-10', 'Breza', 'B', 'ACTIVE', 1550.00),
('haris.begic', 4, '0000000000204', 'Vedad', 'Čustović', '1999-12-03', 'Zenica', 'D', 'COMPLETED', 2350.00),
('haris.begic', 5, '0000000000205', 'Ena', 'Đurić', '2005-03-22', 'Kakanj', 'A', 'ACTIVE', 1450.00),
('haris.begic', 6, '0000000000206', 'Armin', 'Šarić', '2002-08-16', 'Visoko', 'B', 'DROPPED', 1300.00),
('lejla.kovacevic', 1, '0000000000211', 'Amar', 'Ganić', '2002-04-13', 'Kakanj', 'B', 'ACTIVE', 1650.00),
('lejla.kovacevic', 2, '0000000000212', 'Aida', 'Jahić', '2004-01-30', 'Breza', 'B', 'ACTIVE', 1550.00),
('lejla.kovacevic', 3, '0000000000213', 'Emir', 'Musić', '2001-10-07', 'Visoko', 'C', 'ACTIVE', 2150.00),
('lejla.kovacevic', 4, '0000000000214', 'Naida', 'Hadžimuratović', '1999-05-24', 'Zenica', 'D', 'ACTIVE', 2300.00),
('lejla.kovacevic', 5, '0000000000215', 'Belma', 'Čengić', '2000-12-11', 'Kakanj', 'A', 'COMPLETED', 1450.00),
('lejla.kovacevic', 6, '0000000000216', 'Adnan', 'Jusić', '2003-07-02', 'Sarajevo', 'B', 'ACTIVE', 1700.00),
('jasmin.cengic', 1, '0000000000221', 'Lamija', 'Šehić', '2005-02-16', 'Visoko', 'B', 'ACTIVE', 1550.00),
('jasmin.cengic', 2, '0000000000222', 'Eldar', 'Džananović', '2001-09-29', 'Kakanj', 'C', 'ACTIVE', 2100.00),
('jasmin.cengic', 3, '0000000000223', 'Ajla', 'Hasanović', '2004-06-05', 'Breza', 'A', 'ACTIVE', 1400.00),
('jasmin.cengic', 4, '0000000000224', 'Kenan', 'Bašić', '2002-03-18', 'Zenica', 'B', 'ACTIVE', 1700.00),
('jasmin.cengic', 5, '0000000000225', 'Maja', 'Ćatić', '1999-11-20', 'Visoko', 'D', 'COMPLETED', 2300.00),
('jasmin.cengic', 6, '0000000000226', 'Faris', 'Kadić', '2003-08-09', 'Kakanj', 'B', 'ACTIVE', 1650.00),
('amina.hadzic', 1, '0000000000231', 'Armin', 'Delić', '2002-02-22', 'Kakanj', 'B', 'ACTIVE', 1600.00),
('amina.hadzic', 2, '0000000000232', 'Selma', 'Karić', '2004-05-16', 'Visoko', 'B', 'ACTIVE', 1550.00),
('amina.hadzic', 3, '0000000000233', 'Tarik', 'Husić', '2000-10-01', 'Breza', 'C', 'ACTIVE', 2100.00),
('amina.hadzic', 4, '0000000000234', 'Nađa', 'Mahmutović', '2003-12-14', 'Zenica', 'D', 'ACTIVE', 2300.00),
('amina.hadzic', 5, '0000000000235', 'Nedim', 'Begović', '2001-07-26', 'Kakanj', 'A', 'ACTIVE', 1450.00),
('amina.hadzic', 6, '0000000000236', 'Ajla', 'Jusić', '2005-04-08', 'Visoko', 'B', 'DROPPED', 1300.00),
('kenan.saric', 1, '0000000000241', 'Lejla', 'Šarić', '2004-02-03', 'Kakanj', 'B', 'ACTIVE', 1600.00),
('kenan.saric', 2, '0000000000242', 'Harun', 'Kovač', '2002-06-12', 'Visoko', 'C', 'ACTIVE', 2150.00),
('kenan.saric', 3, '0000000000243', 'Merima', 'Hasić', '2000-09-25', 'Breza', 'B', 'ACTIVE', 1550.00),
('kenan.saric', 4, '0000000000244', 'Damir', 'Selimović', '1999-01-17', 'Zenica', 'D', 'ACTIVE', 2350.00),
('kenan.saric', 5, '0000000000245', 'Dženita', 'Lukić', '2003-11-08', 'Kakanj', 'A', 'COMPLETED', 1450.00),
('kenan.saric', 6, '0000000000246', 'Adnan', 'Đulić', '2001-04-20', 'Visoko', 'B', 'ACTIVE', 1700.00);

START TRANSACTION;

INSERT INTO candidates (
    instructor_id, first_name, last_name, jmbg, date_of_birth, address, phone, email, training_status, total_price
)
SELECT ranked.instructor_id, ranked.first_name, ranked.last_name, ranked.jmbg,
       ranked.date_of_birth, ranked.address,
       CONCAT('060 000 ', RIGHT(ranked.jmbg, 4)),
       CONCAT('demo.', ranked.jmbg, '@example.test'),
       ranked.training_status, ranked.total_price
FROM (
    SELECT seed.*, i.instructor_id,
           CASE WHEN seed.instructor_username = 'amila.cehajic' THEN 24 ELSE 8 END AS target_count,
           (SELECT COUNT(*) FROM candidates existing WHERE existing.instructor_id = i.instructor_id) AS existing_count,
           ROW_NUMBER() OVER (PARTITION BY seed.instructor_username ORDER BY seed.seed_slot) AS missing_rank
    FROM tmp_candidate_distribution_seed seed
    JOIN users u ON u.username = seed.instructor_username
    JOIN instructors i ON i.user_id = u.user_id
    WHERE NOT EXISTS (
        SELECT 1 FROM candidates existing WHERE existing.jmbg = seed.jmbg
    )
) ranked
WHERE ranked.missing_rank <= GREATEST(ranked.target_count - ranked.existing_count, 0);

INSERT INTO candidate_categories (candidate_id, category_id, enrollment_date, status)
SELECT c.candidate_id, cat.category_id,
       DATE_ADD('2026-09-01', INTERVAL MOD(seed.seed_slot, 90) DAY),
       c.training_status
FROM tmp_candidate_distribution_seed seed
JOIN candidates c ON c.jmbg = seed.jmbg
JOIN categories cat ON cat.category_code = seed.category_code
WHERE NOT EXISTS (
    SELECT 1 FROM candidate_categories existing
    WHERE existing.candidate_id = c.candidate_id AND existing.category_id = cat.category_id
);

INSERT INTO candidate_documents (candidate_id, document_type_id, status, submission_date)
SELECT c.candidate_id, dt.document_type_id,
       CASE
           WHEN MOD(seed.seed_slot, 5) = 0 OR MOD(seed.seed_slot + dt.document_type_id, 4) <> 0
               THEN 'SUBMITTED'
           ELSE 'MISSING'
       END,
       CASE
           WHEN MOD(seed.seed_slot, 5) = 0 OR MOD(seed.seed_slot + dt.document_type_id, 4) <> 0
               THEN DATE_ADD('2026-11-01', INTERVAL MOD(seed.seed_slot, 28) DAY)
           ELSE NULL
       END
FROM tmp_candidate_distribution_seed seed
JOIN candidates c ON c.jmbg = seed.jmbg
CROSS JOIN document_types dt
WHERE NOT EXISTS (
    SELECT 1 FROM candidate_documents existing
    WHERE existing.candidate_id = c.candidate_id AND existing.document_type_id = dt.document_type_id
);

INSERT INTO payments (candidate_id, amount, payment_date, description)
SELECT c.candidate_id,
       250.00 + MOD(seed.seed_slot * 137, 800),
       DATE_ADD('2026-12-01 10:00:00', INTERVAL MOD(seed.seed_slot, 28) DAY),
       CONCAT('DEMO-RASPODJELA-2026-', seed.jmbg)
FROM tmp_candidate_distribution_seed seed
JOIN candidates c ON c.jmbg = seed.jmbg
WHERE NOT EXISTS (
    SELECT 1 FROM payments existing
    WHERE existing.candidate_id = c.candidate_id
      AND existing.description = CONCAT('DEMO-RASPODJELA-2026-', seed.jmbg)
);

INSERT INTO payments (candidate_id, amount, payment_date, description)
SELECT c.candidate_id, seed.amount, seed.payment_date, seed.description
FROM (
    SELECT '0000000000001' AS jmbg, 350.00 AS amount, '2026-12-03 10:00:00' AS payment_date,
           'DEMO-RASPODJELA-2026-0000000000001' AS description
    UNION ALL SELECT '0000000000002', 450.00, '2026-12-04 10:00:00', 'DEMO-RASPODJELA-2026-0000000000002'
    UNION ALL SELECT '0000000000003', 500.00, '2026-12-05 10:00:00', 'DEMO-RASPODJELA-2026-0000000000003'
) seed
JOIN candidates c ON c.jmbg = seed.jmbg
WHERE NOT EXISTS (
    SELECT 1 FROM payments existing WHERE existing.candidate_id = c.candidate_id
);

INSERT INTO lessons (candidate_id, instructor_id, category_id, lesson_date, lesson_type, lesson_status)
SELECT c.candidate_id, c.instructor_id, cat.category_id,
       CASE WHEN c.training_status = 'ACTIVE'
            THEN DATE_ADD(DATE_ADD('2027-01-03 09:00:00', INTERVAL MOD(seed.seed_slot - 1, 24) DAY), INTERVAL MOD(seed.seed_slot, 7) HOUR)
            ELSE DATE_ADD(DATE_ADD('2026-12-01 09:00:00', INTERVAL MOD(seed.seed_slot - 1, 24) DAY), INTERVAL MOD(seed.seed_slot, 7) HOUR)
       END,
       CASE WHEN MOD(seed.seed_slot, 3) = 0 THEN 'THEORY' ELSE 'PRACTICAL' END,
       CASE c.training_status WHEN 'ACTIVE' THEN 'SCHEDULED' WHEN 'COMPLETED' THEN 'COMPLETED' ELSE 'CANCELLED' END
FROM tmp_candidate_distribution_seed seed
JOIN candidates c ON c.jmbg = seed.jmbg
JOIN categories cat ON cat.category_code = seed.category_code
JOIN candidate_categories cc ON cc.candidate_id = c.candidate_id AND cc.category_id = cat.category_id
WHERE NOT EXISTS (
    SELECT 1 FROM lessons existing
    WHERE existing.candidate_id = c.candidate_id
      AND existing.lesson_date = CASE WHEN c.training_status = 'ACTIVE'
          THEN DATE_ADD(DATE_ADD('2027-01-03 09:00:00', INTERVAL MOD(seed.seed_slot - 1, 24) DAY), INTERVAL MOD(seed.seed_slot, 7) HOUR)
          ELSE DATE_ADD(DATE_ADD('2026-12-01 09:00:00', INTERVAL MOD(seed.seed_slot - 1, 24) DAY), INTERVAL MOD(seed.seed_slot, 7) HOUR)
      END
);

INSERT INTO exams (candidate_id, category_id, exam_type, exam_date, result, score)
SELECT c.candidate_id, cat.category_id,
       CASE WHEN c.training_status = 'ACTIVE' AND MOD(seed.seed_slot, 2) = 0 THEN 'PRACTICAL' ELSE 'THEORY' END,
       CASE WHEN c.training_status = 'ACTIVE'
            THEN DATE_ADD('2027-01-04 10:00:00', INTERVAL MOD(seed.seed_slot - 1, 20) DAY)
            ELSE DATE_ADD('2026-12-02 10:00:00', INTERVAL MOD(seed.seed_slot - 1, 20) DAY)
       END,
       CASE WHEN c.training_status = 'ACTIVE' THEN 'SCHEDULED'
            WHEN MOD(seed.seed_slot, 2) = 0 THEN 'PASSED' ELSE 'FAILED' END,
       CASE WHEN c.training_status = 'ACTIVE' THEN NULL ELSE 55.00 + MOD(seed.seed_slot * 7, 45) END
FROM tmp_candidate_distribution_seed seed
JOIN candidates c ON c.jmbg = seed.jmbg
JOIN categories cat ON cat.category_code = seed.category_code
WHERE NOT EXISTS (
    SELECT 1 FROM exams existing
    WHERE existing.candidate_id = c.candidate_id
      AND existing.category_id = cat.category_id
      AND existing.exam_date = CASE WHEN c.training_status = 'ACTIVE'
          THEN DATE_ADD('2027-01-04 10:00:00', INTERVAL MOD(seed.seed_slot - 1, 20) DAY)
          ELSE DATE_ADD('2026-12-02 10:00:00', INTERVAL MOD(seed.seed_slot - 1, 20) DAY)
      END
);

COMMIT;

SELECT u.username, COUNT(c.candidate_id) AS candidate_count,
       CASE WHEN u.username = 'amila.cehajic' THEN 'cilj: 20-25' ELSE 'cilj: 6-10' END AS target_range
FROM users u
JOIN instructors i ON i.user_id = u.user_id
LEFT JOIN candidates c ON c.instructor_id = i.instructor_id
WHERE u.username IN ('amila.cehajic', 'haris.begic', 'lejla.kovacevic', 'jasmin.cengic', 'amina.hadzic', 'kenan.saric')
GROUP BY u.username
ORDER BY u.username;

DROP TEMPORARY TABLE IF EXISTS tmp_candidate_distribution_seed;