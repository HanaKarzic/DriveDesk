package ba.unze.drivedesk.drivedesk.model;

import java.time.LocalDateTime;

public class UserSettings {

    private int userId;
    private String language;
    private boolean emailNotifications;
    private boolean lessonReminders;
    private LocalDateTime updatedAt;

    public UserSettings(int userId, String language,
                        boolean emailNotifications,
                        boolean lessonReminders,
                        LocalDateTime updatedAt) {
        this.userId = userId;
        this.language = language;
        this.emailNotifications = emailNotifications;
        this.lessonReminders = lessonReminders;
        this.updatedAt = updatedAt;
    }

    public int getUserId() {
        return userId;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public boolean isEmailNotifications() {
        return emailNotifications;
    }

    public void setEmailNotifications(boolean emailNotifications) {
        this.emailNotifications = emailNotifications;
    }

    public boolean isLessonReminders() {
        return lessonReminders;
    }

    public void setLessonReminders(boolean lessonReminders) {
        this.lessonReminders = lessonReminders;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}