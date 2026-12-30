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
