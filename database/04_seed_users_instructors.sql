
USE drivedesk_db;
SET NAMES utf8mb4;


INSERT INTO users (username, password_hash, role_id)
SELECT
    'admin',
    'TEMPORARY_HASH_NOT_FOR_LOGIN',
    role_id
FROM roles
WHERE role_name = 'ADMIN'
  AND NOT EXISTS (
    SELECT 1 FROM users WHERE username = 'admin'
);


INSERT INTO users (username, password_hash, role_id, is_active)
SELECT
    'amila.cehajic',
    'TEMPORARY_HASH_NOT_FOR_LOGIN',
    role_id,
    TRUE
FROM roles
WHERE role_name = 'EMPLOYEE'
  AND NOT EXISTS (
    SELECT 1 FROM users WHERE username = 'amila.cehajic'
);


INSERT INTO users (username, password_hash, role_id, is_active)
SELECT seed.username, 'TEMPORARY_HASH_NOT_FOR_LOGIN', r.role_id, TRUE
FROM (
    SELECT 'haris.begic' AS username
    UNION ALL SELECT 'lejla.kovacevic'
    UNION ALL SELECT 'jasmin.cengic'
    UNION ALL SELECT 'amina.hadzic'
    UNION ALL SELECT 'kenan.saric'
) AS seed
JOIN roles r ON r.role_name = 'EMPLOYEE'
WHERE NOT EXISTS (
    SELECT 1 FROM users u WHERE u.username = seed.username
);


INSERT INTO instructors (user_id, first_name, last_name)
SELECT
    user_id,
    'Amila',
    'Čehajić'
FROM users
WHERE username = 'amila.cehajic'
  AND NOT EXISTS (
    SELECT 1 FROM instructors
    WHERE user_id = users.user_id
);



INSERT INTO instructors (user_id, first_name, last_name, phone, email)
SELECT u.user_id, seed.first_name, seed.last_name, seed.phone, seed.email
FROM (
    SELECT 'haris.begic' AS username, 'Haris' AS first_name, 'Begić' AS last_name,
           '061 222 222' AS phone, 'haris.begic@drivedesk.demo' AS email
    UNION ALL SELECT 'lejla.kovacevic', 'Lejla', 'Kovačević', '061 333 333', 'lejla.kovacevic@drivedesk.demo'
    UNION ALL SELECT 'jasmin.cengic', 'Jasmin', 'Čengić', '061 444 444', 'jasmin.cengic@drivedesk.demo'
    UNION ALL SELECT 'amina.hadzic', 'Amina', 'Hadžić', '061 555 555', 'amina.hadzic@drivedesk.demo'
    UNION ALL SELECT 'kenan.saric', 'Kenan', 'Šarić', '061 666 666', 'kenan.saric@drivedesk.demo'
) AS seed
JOIN users u ON u.username = seed.username
WHERE NOT EXISTS (
    SELECT 1 FROM instructors i WHERE i.user_id = u.user_id
);