USE drivedesk_db;

CREATE TABLE IF NOT EXISTS user_settings (
                                             user_id INT PRIMARY KEY,

                                             language VARCHAR(10) NOT NULL DEFAULT 'bs',

    email_notifications BOOLEAN NOT NULL DEFAULT TRUE,

    lesson_reminders BOOLEAN NOT NULL DEFAULT TRUE,

    updated_at TIMESTAMP NOT NULL
    DEFAULT CURRENT_TIMESTAMP
    ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_user_settings_user
    FOREIGN KEY (user_id)
    REFERENCES users(user_id)
    ON DELETE CASCADE
    ON UPDATE CASCADE
    );

-- Kreiranje početnih postavki za postojeće korisnike.
INSERT INTO user_settings (
    user_id,
    language,
    email_notifications,
    lesson_reminders
)
SELECT
    user_id,
    'bs',
    TRUE,
    TRUE
FROM users
WHERE user_id NOT IN (
    SELECT user_id FROM user_settings
);