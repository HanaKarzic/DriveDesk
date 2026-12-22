package ba.unze.drivedesk.drivedesk.model;

import java.util.Optional;

public enum DocumentVisibility {
    ALL_INSTRUCTORS("Svi instruktori i admin", "Dostupno instruktorima"),
    ADMIN_ONLY("Samo administrator", "Samo admin");

    private final String displayName;
    private final String badgeLabel;

    DocumentVisibility(String displayName, String badgeLabel) {
        this.displayName = displayName;
        this.badgeLabel = badgeLabel;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getBadgeLabel() {
        return badgeLabel;
    }

    public static DocumentVisibility fromDatabaseValue(String value) {
        if (value == null || value.isBlank()) {
            return ALL_INSTRUCTORS;
        }
        try {
            return DocumentVisibility.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return ALL_INSTRUCTORS;
        }
    }

    public static Optional<DocumentVisibility> fromDisplayName(String label) {
        if (label == null) {
            return Optional.empty();
        }
        for (DocumentVisibility v : values()) {
            if (v.displayName.equals(label) || v.badgeLabel.equals(label)) {
                return Optional.of(v);
            }
        }
        return Optional.empty();
    }

    @Override
    public String toString() {
        return displayName;
    }
}
