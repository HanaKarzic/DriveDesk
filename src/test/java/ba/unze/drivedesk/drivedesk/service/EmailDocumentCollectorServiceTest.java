package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.dao.CandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.DocumentDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.CandidateCategoryInfo;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentItem;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentSummary;
import ba.unze.drivedesk.drivedesk.model.Document;
import ba.unze.drivedesk.drivedesk.model.DocumentCategory;
import ba.unze.drivedesk.drivedesk.model.DocumentVisibility;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class EmailDocumentCollectorServiceTest {

    private static class FakeDocumentDAO implements DocumentDAO {
        @Override public int deleteSeedByTitles(java.util.List<String> titles) { return 0; }
        final List<Document> documents = new ArrayList<>();
        final Set<String> processedUids = new HashSet<>();
        final Map<Integer, Set<String>> candidateChecklist = new HashMap<>();
        int nextId = 1;

        @Override
        public List<Document> findAll(boolean includeAdminOnly) {
            return documents;
        }

        @Override
        public Optional<Document> findById(int documentId) {
            return documents.stream().filter(d -> d.getDocumentId() == documentId).findFirst();
        }

        @Override
        public Optional<byte[]> findFileBytesById(int documentId) {
            return findById(documentId).map(Document::getFileData);
        }

        @Override
        public boolean existsByTitle(String title) {
            return documents.stream().anyMatch(d -> d.getTitle().equalsIgnoreCase(title));
        }

        @Override
        public Optional<Document> findLatestByCandidateAndCategory(int candidateId, DocumentCategory category) {
            return documents.stream()
                    .filter(d -> d.getCandidateId() != null && d.getCandidateId() == candidateId && d.getCategory() == category)
                    .findFirst();
        }

        @Override
        public Map<Integer, Document> findLatestByCategoryForCandidates(DocumentCategory category, List<Integer> candidateIds) {
            Map<Integer, Document> out = new HashMap<>();
            for (Integer id : candidateIds) {
                findLatestByCandidateAndCategory(id, category).ifPresent(doc -> out.put(id, doc));
            }
            return out;
        }

        @Override
        public int insert(Document document) {
            document.setDocumentId(nextId++);
            documents.add(document);
            return document.getDocumentId();
        }

        @Override
        public boolean update(Document document, boolean replaceFile) {
            return true;
        }

        @Override
        public boolean deleteById(int documentId) {
            return documents.removeIf(d -> d.getDocumentId() == documentId);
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
            candidateChecklist.computeIfAbsent(candidateId, k -> new HashSet<>()).add(documentTypeName);
        }

        @Override
        public boolean isEmailProcessed(String messageUid) {
            return processedUids.contains(messageUid);
        }

        @Override
        public void markEmailProcessed(String messageUid, String senderEmail, String subject, int documentsSaved) {
            processedUids.add(messageUid);
        }
    }

    private static class FakeCandidateDAO implements CandidateDAO {
        @Override public List<CandidateCategoryInfo> findAllCandidateCategories() { return java.util.Collections.emptyList(); }
        @Override public boolean setArchived(int id, boolean archived) { return true; }
        @Override public int saveWithCategory(ba.unze.drivedesk.drivedesk.model.Candidate c, Integer catId, int lessons, java.time.LocalDate d, ba.unze.drivedesk.drivedesk.model.TrainingStatus s) { return 1; }
        private final List<Candidate> candidates;

        FakeCandidateDAO(List<Candidate> candidates) {
            this.candidates = candidates;
        }

        @Override
        public int insert(Candidate candidate) { return 0; }

        @Override
        public Optional<Candidate> findById(int candidateId) {
            return candidates.stream().filter(c -> c.getCandidateId() == candidateId).findFirst();
        }

        @Override
        public Optional<Candidate> findByJmbg(String jmbg) { return Optional.empty(); }

        @Override
        public List<Candidate> findAll() { return candidates; }

        @Override
        public boolean update(Candidate candidate) { return false; }

        @Override
        public boolean deleteById(int candidateId) { return false; }
    }

    @Test
    void classifiesAttachmentsBySubjectAndFilenameKeywords() {
        assertEquals(DocumentCategory.LJEKARSKO_UVJERENJE,
                EmailDocumentCollectorService.classifyCategory("Ljekarsko uvjerenje - Amir", "nalaz.pdf"));
        assertEquals(DocumentCategory.PRVA_POMOC,
                EmailDocumentCollectorService.classifyCategory("Potvrda prva pomoć", "crveni_kriz.jpg"));
        assertEquals(DocumentCategory.LICNI_DOKUMENTI,
                EmailDocumentCollectorService.classifyCategory("Dokumenti", "cips_prijava.png"));
        assertEquals(DocumentCategory.LICNI_DOKUMENTI,
                EmailDocumentCollectorService.classifyCategory("Lična karta sken", "scan.pdf"));
        assertEquals(DocumentCategory.DOKUMENTACIJA_KANDIDATA,
                EmailDocumentCollectorService.classifyCategory("Upisni obrazac", "prilog.docx"));
    }

    @Test
    void matchesCandidateByEmailNameAndJmbg() {
        Candidate c1 = new Candidate();
        c1.setCandidateId(10);
        c1.setFirstName("Emir");
        c1.setLastName("Hodžić");
        c1.setEmail("emir.hodzic@example.ba");
        c1.setJmbg("1204998190011");

        assertEquals(Optional.of(c1), EmailDocumentCollectorService.matchCandidate(
                "EMIR.HODZIC@example.ba", "Prilog", "", List.of(c1)));
        assertEquals(Optional.of(c1), EmailDocumentCollectorService.matchCandidate(
                "roditelj@example.ba", "Ljekarsko za Emir Hodzic", "", List.of(c1)));
        assertEquals(Optional.of(c1), EmailDocumentCollectorService.matchCandidate(
                "unknown@example.ba", "Dokument", "JMBG kandidata: 1204998190011", List.of(c1)));
    }

    @Test
    void processesEmailStoresInCandidateFolderUpdatesChecklistAndPreventsDuplicates(@TempDir Path tempDir) throws IOException {
        Candidate c1 = new Candidate();
        c1.setCandidateId(7);
        c1.setInstructorId(3);
        c1.setFirstName("Nedžma");
        c1.setLastName("Kovač");
        c1.setEmail("nedzma.kovac@example.ba");

        FakeDocumentDAO docDao = new FakeDocumentDAO();
        DocumentService docService = new DocumentService(docDao, tempDir.resolve("docs"));
        EmailDocumentCollectorService collector = new EmailDocumentCollectorService(
                docDao, new FakeCandidateDAO(List.of(c1)), docService);

        byte[] fakePdf = "%PDF-1.4 Ljekarsko uvjerenje test".getBytes(StandardCharsets.US_ASCII);
        List<EmailDocumentCollectorService.CollectedDocumentResult> firstRun = collector.processIncomingEmail(
                "<msg-1001@mail>",
                "nedzma.kovac@example.ba",
                "Ljekarsko uvjerenje za polaganje",
                "U prilogu šaljem ljekarsko uvjerenje.",
                List.of(
                        new EmailDocumentCollectorService.EmailAttachment("ljekarsko_nedzma.pdf", fakePdf),
                        new EmailDocumentCollectorService.EmailAttachment("virus.exe", fakePdf)
                ),
                List.of(c1),
                1
        );

        assertEquals(1, firstRun.size());
        Document saved = firstRun.get(0).document();
        assertEquals(DocumentCategory.LJEKARSKO_UVJERENJE, saved.getCategory());
        assertEquals(7, saved.getCandidateId());
        assertEquals(3, saved.getInstructorId());
        assertEquals("EMAIL_IMAP", saved.getSource());
        assertTrue(saved.getStoragePath().contains("kandidat_7"));
        assertTrue(Files.isRegularFile(Path.of(saved.getStoragePath())));
        assertTrue(docDao.candidateChecklist.getOrDefault(7, Set.of()).contains("Ljekarsko uvjerenje"));

        String toast = firstRun.get(0).toToastMessage();
        assertTrue(toast.startsWith("Novi dokument automatski pohranjen:"));
        assertTrue(toast.contains("Kategorija: Ljekarsko uvjerenje"));
        assertTrue(toast.contains("(Kandidat: Nedžma Kovač)"));

        // Ponovna obrada istog Message-ID mora biti ignorisana
        List<EmailDocumentCollectorService.CollectedDocumentResult> duplicateRun = collector.processIncomingEmail(
                "<msg-1001@mail>",
                "nedzma.kovac@example.ba",
                "Ljekarsko uvjerenje za polaganje",
                "",
                List.of(new EmailDocumentCollectorService.EmailAttachment("ljekarsko_nedzma.pdf", fakePdf)),
                List.of(c1),
                1
        );
        assertTrue(duplicateRun.isEmpty());
        assertEquals(1, docDao.documents.size());
    }
}
