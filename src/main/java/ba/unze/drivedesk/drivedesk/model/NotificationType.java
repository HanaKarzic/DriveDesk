package ba.unze.drivedesk.drivedesk.model;

/**
 * Tip obavijesti u sistemu DriveDesk (usklađeno sa tabelom notifications).
 */
public enum NotificationType {
    CANDIDATE_ASSIGNED("Dodjela kandidata"),
    CANDIDATE_REASSIGNED("Preraspodjela kandidata"),
    ADMIN_MESSAGE("Poruka administratora"),
    INSTRUCTOR_REPLY("Poruka instruktora"),
    TRAINING_UPDATE("Ažuriranje obuke"),
    SYSTEM("Sistemska obavijest");

    private final String displayLabel;

    NotificationType(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    public static NotificationType fromDbValue(String value) {
        if (value == null || value.isBlank()) {
            return ADMIN_MESSAGE;
        }
        try {
            return NotificationType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return SYSTEM;
        }
    }
}
