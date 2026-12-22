package ba.unze.drivedesk.drivedesk.validation;

import ba.unze.drivedesk.drivedesk.model.Document;
import ba.unze.drivedesk.drivedesk.model.DocumentCategory;
import ba.unze.drivedesk.drivedesk.model.DocumentVisibility;
import ba.unze.drivedesk.drivedesk.model.User;

import java.util.Locale;
import java.util.Set;

/**
 * Direktno testabilna validacija dokumenata i korisničkih prava pristupa bez zavisnosti od JavaFX-a ili baze podataka.
 */
public final class DocumentValidator {

    public static final long MAX_FILE_SIZE_BYTES = 15L * 1024L * 1024L;
    public static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "doc", "docx", "xls", "xlsx", "png", "jpg", "jpeg", "txt"
    );

    private DocumentValidator() {
    }

    public static boolean isAdmin(User user) {
        return user != null
                && user.isActive()
                && user.getRoleName() != null
                && "ADMIN".equalsIgnoreCase(user.getRoleName().trim());
    }

    public static boolean canManageDocuments(User user) {
        return user != null && user.isActive();
    }

    public static boolean canViewDocument(User user, Document document) {
        if (user == null || !user.isActive() || document == null) {
            return false;
        }
        if (isAdmin(user)) {
            return true;
        }
        if (document.getUploadedByUserId() != null && document.getUploadedByUserId() == user.getUserId()) {
            return true;
        }
        return document.getVisibility() == DocumentVisibility.ALL_INSTRUCTORS;
    }

    public static String extractExtension(String fileName) {
        if (fileName == null) {
            return "";
        }
        String trimmed = fileName.trim();
        int dot = trimmed.lastIndexOf('.');
        if (dot < 0 || dot == trimmed.length() - 1) {
            return "";
        }
        return trimmed.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    public static String sanitizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "dokument.pdf";
        }
        String baseName = fileName.replace('\\', '/');
        int lastSlash = baseName.lastIndexOf('/');
        if (lastSlash >= 0) {
            baseName = baseName.substring(lastSlash + 1);
        }
        String cleaned = baseName.replaceAll("[^a-zA-Z0-9._-]", "_");
        while (cleaned.contains("..")) {
            cleaned = cleaned.replace("..", "_");
        }
        if (cleaned.isBlank() || ".".equals(cleaned) || "_".equals(cleaned)) {
            return "dokument.pdf";
        }
        return cleaned.length() > 180 ? cleaned.substring(cleaned.length() - 180) : cleaned;
    }

    public static String resolveMimeType(String extension) {
        if (extension == null) {
            return "application/octet-stream";
        }
        return switch (extension.toLowerCase(Locale.ROOT)) {
            case "pdf" -> "application/pdf";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xls" -> "application/vnd.ms-excel";
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            case "txt" -> "text/plain";
            default -> "application/octet-stream";
        };
    }

    public static String validateNewDocument(String title,
                                             String description,
                                             DocumentCategory category,
                                             DocumentVisibility visibility,
                                             String fileName,
                                             long fileSize) {
        String metadataError = validateMetadata(title, description, category, visibility);
        if (metadataError != null) {
            return metadataError;
        }
        if (fileName == null || fileName.isBlank()) {
            return "Odaberite datoteku s računara.";
        }
        String ext = extractExtension(fileName);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            return "Format ." + (ext.isEmpty() ? "?" : ext) + " nije podržan. Podržani formati: PDF, DOC/DOCX, XLS/XLSX, PNG/JPG, TXT.";
        }
        if (fileSize <= 0) {
            return "Odabrana datoteka je prazna.";
        }
        if (fileSize > MAX_FILE_SIZE_BYTES) {
            return "Datoteka premašuje maksimalnu dozvoljenu veličinu od 15 MB.";
        }
        return null;
    }

    public static String validateMetadata(String title,
                                          String description,
                                          DocumentCategory category,
                                          DocumentVisibility visibility) {
        if (title == null || title.trim().length() < 2) {
            return "Naziv dokumenta mora sadržavati najmanje 2 znaka.";
        }
        if (title.trim().length() > 150) {
            return "Naziv dokumenta može sadržavati najviše 150 znakova.";
        }
        if (description != null && description.trim().length() > 500) {
            return "Opis dokumenta može sadržavati najviše 500 znakova.";
        }
        if (category == null) {
            return "Odaberite kategoriju dokumenta.";
        }
        if (visibility == null) {
            return "Odaberite prava pristupa dokumentu.";
        }
        return null;
    }
}
