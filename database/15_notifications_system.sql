-- =========================================================
-- DD 35: Sistem obavijesti između administratora i instruktora
-- DD-129: Struktura tabele notifications u bazi podataka
-- DD-130: Povezivanje obavijesti s korisničkim računima (recipient_user_id, sender_user_id)
-- DD-131: Razlikovanje pročitanih i nepročitanih obavijesti (is_read, read_at)
-- =========================================================

USE drivedesk_db;

CREATE TABLE IF NOT EXISTS notifications (
    notification_id INT AUTO_INCREMENT PRIMARY KEY,
    recipient_user_id INT NOT NULL,
    sender_user_id INT NULL,
    candidate_id INT NULL,
    notification_type ENUM(
        'CANDIDATE_ASSIGNED',
        'CANDIDATE_REASSIGNED',
        'ADMIN_MESSAGE',
        'INSTRUCTOR_REPLY',
        'TRAINING_UPDATE',
        'SYSTEM'
    ) NOT NULL DEFAULT 'ADMIN_MESSAGE',
    title VARCHAR(150) NOT NULL,
    message TEXT NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    read_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_notifications_recipient
        FOREIGN KEY (recipient_user_id)
            REFERENCES users(user_id)
            ON UPDATE CASCADE
            ON DELETE CASCADE,

    CONSTRAINT fk_notifications_sender
        FOREIGN KEY (sender_user_id)
            REFERENCES users(user_id)
            ON UPDATE CASCADE
            ON DELETE SET NULL,

    CONSTRAINT fk_notifications_candidate
        FOREIGN KEY (candidate_id)
            REFERENCES candidates(candidate_id)
            ON UPDATE CASCADE
            ON DELETE SET NULL,

    INDEX idx_notifications_recipient_read (recipient_user_id, is_read, created_at),
    INDEX idx_notifications_created (created_at)
) ENGINE=InnoDB;

-- Početne testne obavijesti (nepročitane i pročitane) za instruktore i administratora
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
    rec.user_id,
    snd.user_id,
    cand.candidate_id,
    seed.notification_type,
    seed.title,
    seed.message,
    seed.is_read,
    seed.read_at,
    seed.created_at
FROM (
    SELECT
        'amila.cehajic' AS recipient_username,
        'admin' AS sender_username,
        '0000000000009' AS candidate_jmbg,
        'CANDIDATE_ASSIGNED' AS notification_type,
        'Dodijeljen Vam je novi kandidat' AS title,
        'Administrator Marko Horvat Vam je dodijelio kandidata Ena Smajić (Kat. B). Molimo provjerite teorijski i praktični raspored.' AS message,
        FALSE AS is_read,
        NULL AS read_at,
        '2026-12-16 08:10:00' AS created_at
    UNION ALL
    SELECT
        'amila.cehajic',
        'admin',
        NULL,
        'ADMIN_MESSAGE',
        'Priprema ispitnog spiska za decembar',
        'Molimo da do petka potvrdite spremnost kandidata za decembarski ispitni rok u Zenici.',
        TRUE,
        '2026-12-15 17:20:00',
        '2026-12-15 14:00:00'
    UNION ALL
    SELECT
        'admin',
        'amila.cehajic',
        NULL,
        'INSTRUCTOR_REPLY',
        'Odgovor instruktora: Amila Čehajić',
        'Spisak kandidata za decembarski rok je provjeren. Svi aktivni kandidati imaju uredno ljekarsko uvjerenje.',
        FALSE,
        NULL,
        '2026-12-16 08:35:00'
) AS seed
JOIN users rec ON rec.username = seed.recipient_username
LEFT JOIN users snd ON snd.username = seed.sender_username
LEFT JOIN candidates cand ON cand.jmbg = seed.candidate_jmbg
WHERE NOT EXISTS (
    SELECT 1
    FROM notifications n
    WHERE n.recipient_user_id = rec.user_id
      AND n.title = seed.title
      AND n.created_at = seed.created_at
);
