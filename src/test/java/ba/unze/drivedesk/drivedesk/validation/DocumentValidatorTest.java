package ba.unze.drivedesk.drivedesk.validation;

import ba.unze.drivedesk.drivedesk.model.Document;
import ba.unze.drivedesk.drivedesk.model.DocumentCategory;
import ba.unze.drivedesk.drivedesk.model.DocumentVisibility;
import ba.unze.drivedesk.drivedesk.model.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DocumentValidatorTest {

    private User makeUser(String role, boolean active) {
        return new User(1, "user." + role.toLowerCase(), "hash", role, active);
    }

    @Test
    void shouldAcceptSupportedPdfAndOfficeDocuments() {
        assertNull(DocumentValidator.validateNewDocument(
                "Pravilnik 2026",
                "Zvanični pravilnik autoškole.",
                DocumentCategory.PRAVILNICI,
                DocumentVisibility.ALL_INSTRUCTORS,
                "pravilnik.pdf",
                2048
        ));
        assertNull(DocumentValidator.validateNewDocument(
                "Prijava za ispit",
                "",
                DocumentCategory.ISPITI,
                DocumentVisibility.ALL_INSTRUCTORS,
                "prijava.docx",
                4096
        ));
    }

    @Test
    void shouldRejectUnsupportedFormatsAndOversizedFiles() {
        String extError = DocumentValidator.validateNewDocument(
                "Skripta",
                "",
                DocumentCategory.OSTALO,
                DocumentVisibility.ADMIN_ONLY,
                "virus.exe",
                1024
        );
        assertNotNull(extError);

        String sizeError = DocumentValidator.validateNewDocument(
                "Veliki fajl",
                "",
                DocumentCategory.OSTALO,
                DocumentVisibility.ADMIN_ONLY,
                "veliki.pdf",
                DocumentValidator.MAX_FILE_SIZE_BYTES + 1
        );
        assertNotNull(sizeError);
    }

    @Test
    void shouldSanitizePathTraversalFilenames() {
        String sanitized = DocumentValidator.sanitizeFileName("../../etc/passwd.pdf");
        assertFalse(sanitized.contains(".."));
        assertFalse(sanitized.contains("/"));
        assertFalse(sanitized.contains("\\"));
        assertTrue(sanitized.endsWith(".pdf"));
    }

    @Test
    void shouldEnforceRoleVisibilityPermissions() {
        User admin = makeUser("ADMIN", true);
        User instructor = makeUser("EMPLOYEE", true);
        User inactiveAdmin = makeUser("ADMIN", false);

        Document publicDoc = new Document();
        publicDoc.setVisibility(DocumentVisibility.ALL_INSTRUCTORS);

        Document adminDoc = new Document();
        adminDoc.setVisibility(DocumentVisibility.ADMIN_ONLY);

        assertTrue(DocumentValidator.canViewDocument(admin, adminDoc));
        assertTrue(DocumentValidator.canViewDocument(admin, publicDoc));
        assertTrue(DocumentValidator.canViewDocument(instructor, publicDoc));
        assertFalse(DocumentValidator.canViewDocument(instructor, adminDoc));
        assertFalse(DocumentValidator.canViewDocument(inactiveAdmin, publicDoc));
    }
}
