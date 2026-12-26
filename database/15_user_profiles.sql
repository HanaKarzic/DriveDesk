
USE drivedesk_db;

-- =====================================================
-- DD-23: Tabela korisnickih profila
-- =====================================================

CREATE TABLE IF NOT EXISTS user_profiles (
                                             user_id INT NOT NULL,
                                             first_name VARCHAR(50) NOT NULL DEFAULT '',
    last_name VARCHAR(50) NOT NULL DEFAULT '',
    email VARCHAR(100) DEFAULT NULL,
    phone VARCHAR(30) DEFAULT NULL,
    profile_image_path VARCHAR(500) DEFAULT NULL,

    PRIMARY KEY (user_id),

    CONSTRAINT fk_user_profiles_users
    FOREIGN KEY (user_id)
    REFERENCES users(user_id)
    ON DELETE CASCADE
    ON UPDATE CASCADE

    ) ENGINE=InnoDB
    DEFAULT CHARSET=utf8mb4
    COLLATE=utf8mb4_unicode_ci;


-- =====================================================
-- Prenos postojecih podataka instruktora
-- =====================================================

INSERT IGNORE INTO user_profiles (
    user_id,
    first_name,
    last_name,
    email,
    phone
)
SELECT
    u.user_id,
    COALESCE(i.first_name, ''),
    COALESCE(i.last_name, ''),
    i.email,
    i.phone
FROM users u
         LEFT JOIN instructors i
                   ON i.user_id = u.user_id;


-- =====================================================
-- Provjera migracije
-- =====================================================

SELECT
    u.user_id,
    u.username,
    r.role_name,
    up.first_name,
    up.last_name,
    up.email,
    up.phone,
    up.profile_image_path
FROM users u
         INNER JOIN roles r
                    ON r.role_id = u.role_id
         LEFT JOIN user_profiles up
                   ON up.user_id = u.user_id
ORDER BY u.user_id;
