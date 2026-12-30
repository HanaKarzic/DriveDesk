USE drivedesk_db;

-- Demonstracijsko vozilo za svakog instruktora u bazi (VW Golf VII, VW Golf VIII,
-- Audi A3, Škoda Octavia, MAN TGL 12.220, Renault Clio V).
-- Idempotentno: ponovno izvršavanje ne pravi duplikate i čuva postojeća zaduženja.
INSERT INTO vehicles (
    make, model, plate, model_year, category, fuel_transmission, instructor_id, mileage,
    last_service_mileage, last_service_date, last_service_type,
    registration_expiry, technical_inspection_expiry, service_status
)
SELECT
    CASE MOD(i.instructor_id - 1, 6)
        WHEN 0 THEN 'Volkswagen'
        WHEN 1 THEN 'Volkswagen'
        WHEN 2 THEN 'Audi'
        WHEN 3 THEN 'Škoda'
        WHEN 4 THEN 'MAN'
        ELSE 'Renault'
    END,
    CASE MOD(i.instructor_id - 1, 6)
        WHEN 0 THEN 'Golf VII'
        WHEN 1 THEN 'Golf VIII'
        WHEN 2 THEN 'A3'
        WHEN 3 THEN 'Octavia'
        WHEN 4 THEN 'TGL 12.220'
        ELSE 'Clio V'
    END,
    CONCAT('A', LPAD(MOD(i.instructor_id * 17, 90) + 10, 2, '0'), '-K-', LPAD(i.instructor_id * 111, 3, '0')),
    CASE MOD(i.instructor_id - 1, 6)
        WHEN 0 THEN 2019
        WHEN 1 THEN 2022
        WHEN 2 THEN 2021
        WHEN 3 THEN 2022
        WHEN 4 THEN 2020
        ELSE 2023
    END,
    CASE MOD(i.instructor_id - 1, 6)
        WHEN 4 THEN 'C'
        ELSE 'B'
    END,
    CASE MOD(i.instructor_id - 1, 6)
        WHEN 0 THEN 'Dizel · Manuelni'
        WHEN 1 THEN 'Dizel · Automatik'
        WHEN 2 THEN 'Dizel · Manuelni'
        WHEN 3 THEN 'Benzin · Manuelni'
        WHEN 4 THEN 'Dizel · Manuelni'
        ELSE 'Benzin · Manuelni'
    END,
    i.instructor_id,
    CASE MOD(i.instructor_id - 1, 6)
        WHEN 0 THEN 148200
        WHEN 1 THEN 64500
        WHEN 2 THEN 92400
        WHEN 3 THEN 81300
        WHEN 4 THEN 215000
        ELSE 42700
    END,
    CASE MOD(i.instructor_id - 1, 6)
        WHEN 0 THEN 139000
        WHEN 1 THEN 58200
        WHEN 2 THEN 80500
        WHEN 3 THEN 76000
        WHEN 4 THEN 199500
        ELSE 36500
    END,
    DATE_SUB(CURDATE(), INTERVAL (45 + MOD(i.instructor_id, 6) * 20) DAY),
    CASE MOD(i.instructor_id - 1, 6) WHEN 4 THEN 'VELIKI' ELSE 'MALI' END,
    DATE_ADD(CURDATE(), INTERVAL (CASE MOD(i.instructor_id - 1, 6)
        WHEN 0 THEN 12
        WHEN 1 THEN 167
        WHEN 2 THEN 245
        WHEN 3 THEN 24
        WHEN 4 THEN 198
        ELSE 310
    END) DAY),
    DATE_ADD(CURDATE(), INTERVAL (CASE MOD(i.instructor_id - 1, 6)
        WHEN 0 THEN 12
        WHEN 1 THEN 167
        WHEN 2 THEN 15
        WHEN 3 THEN 24
        WHEN 4 THEN 198
        ELSE 310
    END) DAY),
    CASE MOD(i.instructor_id - 1, 6)
        WHEN 2 THEN 'NA_SERVISU'
        ELSE 'AKTIVNO'
    END
FROM instructors i
WHERE NOT EXISTS (
    SELECT 1
    FROM vehicles v
    WHERE v.instructor_id = i.instructor_id
);
