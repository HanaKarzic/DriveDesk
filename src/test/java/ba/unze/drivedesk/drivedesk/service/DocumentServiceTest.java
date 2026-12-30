package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.dao.DocumentDAO;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentItem;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentSummary;
import ba.unze.drivedesk.drivedesk.model.Document;
import ba.unze.drivedesk.drivedesk.model.DocumentCategory;
import ba.unze.drivedesk.drivedesk.model.DocumentVisibility;
import ba.unze.drivedesk.drivedesk.model.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DocumentServiceTest {

    private static class InMemoryDocumentDAO implements DocumentDAO {
        final List<Document> store = new ArrayList<>();
        final Set<String> processedEmails = new HashSet<>();
        final Map<Integer, Set<String>> submittedChecklist = new HashMap<>();
        int seq = 1;

        @Override
        public List<Document> findAll(boolean includeAdminOnly) {
            return store.stream()
                    .filter(d -> includeAdminOnly || d.getVisibility() == DocumentVisibility.ALL_INSTRUCTORS)
                    .toList();
        }

        @Override
        public Optional<Document> findById(int documentId) {
            return store.stream().filter(d -> d.getDocumentId() == documentId).findFirst();
        }

        @Override
        public Optional<byte[]> findFileBytesById(int documentId) {
            return findById(documentId).map(Document::getFileData).filter(b -> b != null && b.length > 0);
        }

        @Override
        public boolean existsByTitle(String title) {
            return store.stream().anyMatch(d -> title != null && title.equalsIgnoreCase(d.getTitle()));
        }

        @Override
        public int deleteSeedByTitles(List<String> titles) {
            if (titles == null || titles.isEmpty()) return 0;
            int before = store.size();
            store.removeIf(d -> "SEED".equalsIgnoreCase(d.getSource()) && titles.contains(d.getTitle()));
            return before - store.size();
        }

        @Override
        public Optional<Document> findLatestByCandidateAndCategory(int candidateId, DocumentCategory category) {
            return store.stream()
                    .filter(d -> d.getCandidateId() != null && d.getCandidateId() == candidateId)
                    .filter(d -> d.getCategory() == category)
                    .max(Comparator.comparingInt(Document::getDocumentId));
        }

        @Override
        public Map<Integer, Document> findLatestByCategoryForCandidates(DocumentCategory category, List<Integer> candidateIds) {
            Map<Integer, Document> map = new HashMap<>();
            if (candidateIds == null) return map;
            for (Integer id : candidateIds) {
                if (id != null) {
                    findLatestByCandidateAndCategory(id, category).ifPresent(doc -> map.put(id, doc));
                }
            }
            return map;
        }

        @Override
        public int insert(Document document) {
            document.setDocumentId(seq++);
            store.add(document);
            return document.getDocumentId();
        }

        @Override
        public boolean update(Document document, boolean replaceFile) {
            return findById(document.getDocumentId()).isPresent();
        }

        @Override
        public boolean deleteById(int documentId) {
            return store.removeIf(d -> d.getDocumentId() == documentId);
        }

        @Override
        public List<CandidateDocumentSummary> findCandidateDocumentSummaries(Integer instructorIdFilter) {
            return List.of();
        }

        @Override
        public void saveCandidateDocumentStates(int candidateId, List<CandidateDocumentItem> items, String note) {
        }

        @Override
        public void markCandidateDocumentSubmitted(int candidateId, String documentTypeName, String note) {
            submittedChecklist.computeIfAbsent(candidateId, k -> new HashSet<>()).add(documentTypeName);
        }

        @Override
        public boolean isEmailProcessed(String messageUid) {
            return messageUid != null && processedEmails.contains(messageUid);
        }

        @Override
        public void markEmailProcessed(String messageUid, String senderEmail, String subject, int documentsSaved) {
            if (messageUid != null) {
                processedEmails.add(messageUid);
            }
        }
    }

    @Test
    void adminAndActiveInstructorHaveFullManagementWhileInactiveUsersAreBlocked(@TempDir Path tempDir) throws IOException {
        InMemoryDocumentDAO dao = new InMemoryDocumentDAO();
        Path storageDir = tempDir.resolve("storage");
        DocumentService service = new DocumentService(dao, storageDir);

        User admin = new User(1, "admin", "h", "ADMIN", true);
        User instructor = new User(2, "amila.cehajic", "h", "EMPLOYEE", true);
        User inactiveInstructor = new User(3, "inactive", "h", "EMPLOYEE", false);

        Path pdfSource = tempDir.resolve("pravilnik.pdf");
        Files.writeString(pdfSource, "%PDF-1.4 Test Content", StandardCharsets.US_ASCII);

        Document publicDoc = service.addDocument(
                admin,
                "Pravilnik polaganja",
                "Javno dostupno instruktorima",
                DocumentCategory.PRAVILNICI,
                DocumentVisibility.ALL_INSTRUCTORS,
                null,
                pdfSource
        );
        Document secretDoc = service.addDocument(
                admin,
                "Interni obračun",
                "Samo admin",
                DocumentCategory.FINANSIJE,
                DocumentVisibility.ADMIN_ONLY,
                null,
                pdfSource
        );

        assertEquals(2, service.findAccessibleDocuments(admin).size());
        List<Document> instructorDocs = service.findAccessibleDocuments(instructor);
        assertEquals(1, instructorDocs.size());
        assertEquals(publicDoc.getDocumentId(), instructorDocs.get(0).getDocumentId());

        // Aktivan instruktor može dodavati, uređivati, čitati i brisati dostupne dokumente, ali ne i tuđe ADMIN_ONLY dokumente
        byte[] loaded = service.loadReadableBytes(instructor, publicDoc);
        assertTrue(loaded.length > 0);
        assertThrows(SecurityException.class, () -> service.loadReadableBytes(instructor, secretDoc));
        assertThrows(SecurityException.class, () -> service.deleteDocument(instructor, secretDoc.getDocumentId()));

        Document instructorDoc = service.addDocument(
                instructor, "Prilog kandidata", "Ljekarsko", DocumentCategory.LJEKARSKO_UVJERENJE,
                DocumentVisibility.ALL_INSTRUCTORS, null, pdfSource);
        assertTrue(instructorDoc.getDocumentId() > 0);
        assertTrue(service.updateDocument(
                instructor, instructorDoc, "Prilog kandidata (ažuriran)", "Novi opis",
                DocumentCategory.LJEKARSKO_UVJERENJE, DocumentVisibility.ALL_INSTRUCTORS, null, null));
        assertTrue(service.deleteDocument(instructor, instructorDoc.getDocumentId()));

        // Neaktivan korisnik ne smije vršiti izmjene
        assertThrows(SecurityException.class, () -> service.addDocument(
                inactiveInstructor, "Neovlašten", "", DocumentCategory.OSTALO, DocumentVisibility.ALL_INSTRUCTORS, null, pdfSource));

        // Admin može ažurirati i obrisati
        assertTrue(service.updateDocument(
                admin, publicDoc, "Pravilnik polaganja (ažuriran)", "Novi opis",
                DocumentCategory.PRAVILNICI, DocumentVisibility.ALL_INSTRUCTORS, null, null));
        assertTrue(service.deleteDocument(admin, secretDoc.getDocumentId()));
        assertEquals(1, service.findAccessibleDocuments(admin).size());
    }

    @Test
    void seedSystemDocumentsCreatesSixValidBiHPdfsWithoutDuplicates(@TempDir Path tempDir) throws IOException {
        InMemoryDocumentDAO dao = new InMemoryDocumentDAO();
        Path storageDir = tempDir.resolve("documents");
        DocumentService service = new DocumentService(dao, storageDir);

        int firstSeed = service.seedSystemDocumentsIfMissing();
        int secondSeed = service.seedSystemDocumentsIfMissing();

        assertEquals(6, firstSeed);
        assertEquals(0, secondSeed);
        assertEquals(6, dao.store.size());
        assertEquals(Set.of(
                "Evidencioni_karton_prakticne_obuke_35_casova_BiH.pdf",
                "Prijava_za_polaganje_vozackog_ispita_Obrazac_BiH.pdf",
                "ZOOBS_BiH_Izvod_za_kandidate.pdf",
                "Pravilnik_o_nacinu_i_uslovima_organizovanja_ispita_BiH.pdf",
                "Ugovor_o_osposobljavanju_kandidata_BiH.pdf",
                "Potvrda_o_zavrsenoj_obuci_BiH.pdf"
        ), dao.store.stream().map(Document::getFileName)
                .collect(java.util.stream.Collectors.toSet()));

        for (Document doc : dao.store) {
            Path diskFile = Path.of(doc.getStoragePath());
            assertTrue(Files.isRegularFile(diskFile), "Nedostaje generisani PDF na disku: " + diskFile);
            String head = new String(Files.readAllBytes(diskFile), 0, 8, StandardCharsets.US_ASCII);
            assertTrue(head.startsWith("%PDF-"));
            assertEquals("SEED", doc.getSource());
        }
    }
}

