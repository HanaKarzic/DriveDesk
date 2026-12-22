package ba.unze.drivedesk.drivedesk.model;

import java.util.Optional;

public enum DocumentCategory {
    PRAVILNICI("Pravilnici", "Pravilnici"),
    OBRASCI("Obrasci", "Obrasci"),
    EVIDENCIJA("Evidencija", "Evidencija"),
    LJEKARSKO_UVJERENJE("Ljekarsko uvjerenje", "Ljekarsko"),
    PRVA_POMOC("Prva pomoć", "Prva pomoć"),
    LICNI_DOKUMENTI("Lični dokumenti", "Lični dok."),
    DOKUMENTACIJA_KANDIDATA("Dokumentacija kandidata", "Kandidati"),
    ISPITI("Ispitni materijali", "Ispiti"),
    FINANSIJE("Finansijska dokumentacija", "Finansije"),
    OSTALO("Ostali dokumenti", "Ostalo");

    private final String displayName;
    private final String shortLabel;

    DocumentCategory(String displayName, String shortLabel) {
        this.displayName = displayName;
        this.shortLabel = shortLabel;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getShortLabel() {
        return shortLabel;
    }

    public static DocumentCategory fromDatabaseValue(String value) {
        if (value == null || value.isBlank()) {
            return OSTALO;
        }
        String normalized = value.trim().toUpperCase();
        if ("KANDIDATI".equals(normalized)) {
            return DOKUMENTACIJA_KANDIDATA;
        }
        try {
            return DocumentCategory.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            return OSTALO;
        }
    }

    public static Optional<DocumentCategory> fromDisplayName(String label) {
        if (label == null) {
            return Optional.empty();
        }
        for (DocumentCategory cat : values()) {
            if (cat.displayName.equalsIgnoreCase(label) || cat.shortLabel.equalsIgnoreCase(label)) {
                return Optional.of(cat);
            }
        }
        return Optional.empty();
    }

    @Override
    public String toString() {
        return displayName;
    }
}
