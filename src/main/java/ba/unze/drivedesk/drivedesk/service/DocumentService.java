package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.dao.DocumentDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLDocumentDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentItem;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentSummary;
import ba.unze.drivedesk.drivedesk.model.Document;
import ba.unze.drivedesk.drivedesk.model.DocumentCategory;
import ba.unze.drivedesk.drivedesk.model.DocumentVisibility;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.util.PdfDocumentGenerator;
import ba.unze.drivedesk.drivedesk.validation.DocumentValidator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class DocumentService {

    private static final Locale BS_LOCALE = Locale.forLanguageTag("bs-BA");
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy. HH:mm");
    private static volatile boolean startupSeedDone = false;

    public record DocumentSummary(
            int totalCount,
            int instructorAccessibleCount,
            int adminOnlyCount,
            int pdfCount
    ) {
    }

    private record SystemSeedSpec(
            String title,
            String description,
            DocumentCategory category,
            String fileName,
            byte[] pdfBytes
    ) {
    }

    private final DocumentDAO documentDAO;
    private final Path storageDirectory;

    public DocumentService() {
        this(new MySQLDocumentDAO(), resolveDefaultStorageDirectory());
    }

    public DocumentService(DocumentDAO documentDAO, Path storageDirectory) {
        this.documentDAO = Objects.requireNonNull(documentDAO, "DocumentDAO je obavezan.");
        this.storageDirectory = Objects.requireNonNull(storageDirectory, "Direktorij pohrane je obavezan.")
                .toAbsolutePath().normalize();
    }

    public static Path resolveDefaultStorageDirectory() {
        Path projectRelative = Paths.get("storage", "documents").toAbsolutePath().normalize();
        try {
            Files.createDirectories(projectRelative);
            if (Files.isWritable(projectRelative)) {
                return projectRelative;
            }
        } catch (IOException ignored) {
        }
        return Paths.get(System.getProperty("user.home"), ".drivedesk", "storage", "documents")
                .toAbsolutePath().normalize();
    }

    public Path getStorageDirectory() {
        return storageDirectory;
    }

    /**
     * Automatski generiše početne realistične BiH PDF dokumente u lokalnom folderu storage/documents/
     * i upisuje ih u tabelu documents ako već nisu prisutni. Također nadograđuje ranije generičke SEED zapise.
     */
    public synchronized int seedSystemDocumentsIfMissing() {
        LocalDate today = LocalDate.now();
        List<SystemSeedSpec> seeds = List.of(
                new SystemSeedSpec("Evidencioni karton prakticne obuke 35 casova BiH",
                        "Radni predlozak evidencije 35 casova za B kategoriju; nije sluzbeni obrazac.",
                        DocumentCategory.EVIDENCIJA,
                        "Evidencioni_karton_prakticne_obuke_35_casova_BiH.pdf",
                        PdfDocumentGenerator.buildTrainingLogBiHTemplate(today)),
                new SystemSeedSpec("Prijava za polaganje vozackog ispita Obrazac BiH",
                        "Interni predlozak prema strukturi Priloga 1 Pravilnika; za predaju koristite vazeci obrazac nadleznog organa.",
                        DocumentCategory.OBRASCI,
                        "Prijava_za_polaganje_vozackog_ispita_Obrazac_BiH.pdf",
                        PdfDocumentGenerator.buildExamApplicationBiHTemplate(today)),
                new SystemSeedSpec("ZOOBS BiH Izvod za kandidate",
                        "Informativni sazetak odabranih odredbi ZOOBS-a; nije sluzbeni prepis zakona.",
                        DocumentCategory.PRAVILNICI,
                        "ZOOBS_BiH_Izvod_za_kandidate.pdf",
                        PdfDocumentGenerator.buildZoobsBiHReference(today)),
                new SystemSeedSpec("Pravilnik o nacinu i uslovima organizovanja ispita BiH",
                        "Informativni pregled organizacije ispita prema Pravilniku; provjeriti vazeci sluzbeni tekst.",
                        DocumentCategory.PRAVILNICI,
                        "Pravilnik_o_nacinu_i_uslovima_organizovanja_ispita_BiH.pdf",
                        PdfDocumentGenerator.buildExamRulesReferenceBiH(today)),
                new SystemSeedSpec("Ugovor o osposobljavanju kandidata BiH",
                        "Interni radni predlozak ugovora za pregled i popunjavanje.",
                        DocumentCategory.OBRASCI,
                        "Ugovor_o_osposobljavanju_kandidata_BiH.pdf",
                        PdfDocumentGenerator.buildTrainingAgreementTemplate(today)),
                new SystemSeedSpec("Potvrda o zavrsenoj obuci BiH",
                        "Interni radni predlozak; potvrdu izdaje ovlasteni izdavalac nakon provjere evidencije.",
                        DocumentCategory.OBRASCI,
                        "Potvrda_o_zavrsenoj_obuci_BiH.pdf",
                        PdfDocumentGenerator.buildTrainingCompletionCertificateTemplate(today))
        );
        Map<String, String> previousFileNames = Map.of(
                "Evidencioni_karton_prakticne_obuke_35_casova_BiH.pdf", "Evidencioni_karton_prakticne_obuke_35_casova.pdf",
                "Prijava_za_polaganje_vozackog_ispita_Obrazac_BiH.pdf", "Prijava_za_polaganje_ispita_Obrazac_BiH.pdf",
                "Pravilnik_o_nacinu_i_uslovima_organizovanja_ispita_BiH.pdf", "Pravilnik_o_ispitima_BiH.pdf"
        );

        int createdCount = 0;
        boolean databaseAvailable = true;
        List<Document> storedDocuments = new ArrayList<>();
        try {
            Files.createDirectories(storageDirectory);
        } catch (Exception ignored) {
            startupSeedDone = false;
            return 0;
        }
        try {
            storedDocuments.addAll(documentDAO.findAll(true));
        } catch (Exception ignored) {
            databaseAvailable = false;
        }

        for (SystemSeedSpec spec : seeds) {
            try {
                String safeName = DocumentValidator.sanitizeFileName(spec.fileName());
                Path fileTarget = storageDirectory.resolve(safeName).normalize();
                if (!fileTarget.startsWith(storageDirectory)) {
                    databaseAvailable = false;
                    continue;
                }
                String previousName = previousFileNames.get(safeName);
                Document doc = storedDocuments.stream()
                        .filter(item -> safeName.equalsIgnoreCase(item.getFileName())
                                || (previousName != null && previousName.equalsIgnoreCase(item.getFileName()))
                                || spec.title().equalsIgnoreCase(item.getTitle()))
                        .findFirst().orElse(null);
                byte[] pdfBytes;
                boolean replaceSystemSeed = doc != null && "SEED".equalsIgnoreCase(doc.getSource());
                if (!replaceSystemSeed && Files.isRegularFile(fileTarget) && Files.size(fileTarget) > 0) {
                    pdfBytes = Files.readAllBytes(fileTarget);
                } else {
                    pdfBytes = spec.pdfBytes();
                    Files.write(fileTarget, pdfBytes);
                }

                boolean isNew = doc == null;
                if (isNew) doc = new Document();
                doc.setTitle(spec.title());
                doc.setDescription(spec.description());
                doc.setCategory(spec.category());
                doc.setVisibility(DocumentVisibility.ALL_INSTRUCTORS);
                doc.setFileName(safeName);
                doc.setMimeType("application/pdf");
                doc.setFileExtension("pdf");
                doc.setFileSize(pdfBytes.length);
                doc.setStoragePath(fileTarget.toString());
                doc.setFileData(pdfBytes);
                doc.setSource("SEED");
                if (doc.getUploadedAt() == null) doc.setUploadedAt(LocalDateTime.now());
                doc.setUpdatedAt(LocalDateTime.now());

                if (isNew) {
                    documentDAO.insert(doc);
                    createdCount++;
                    storedDocuments.add(doc);
                } else if (!documentDAO.update(doc, true)) {
                    databaseAvailable = false;
                }
            } catch (Exception ignored) {
                databaseAvailable = false;
            }
        }
        startupSeedDone = databaseAvailable;
        return createdCount;
    }
    public static boolean isStartupSeedDone() {
        return startupSeedDone;
    }

    public List<Document> findAccessibleDocuments(User currentUser) {
        if (currentUser == null || !currentUser.isActive()) {
            return List.of();
        }
        return documentDAO.findAll(true).stream()
                .filter(doc -> DocumentValidator.canViewDocument(currentUser, doc))
                .toList();
    }

    public List<Document> filterDocuments(List<Document> documents,
                                          String searchQuery,
                                          DocumentCategory categoryFilter,
                                          String extensionFilter,
                                          DocumentVisibility visibilityFilter) {
        if (documents == null || documents.isEmpty()) {
            return List.of();
        }
        String query = searchQuery == null ? "" : searchQuery.trim().toLowerCase(BS_LOCALE);
        String extFilter = extensionFilter == null ? "" : extensionFilter.trim().toLowerCase(Locale.ROOT);

        return documents.stream()
                .filter(doc -> {
                    if (query.isEmpty()) {
                        return true;
                    }
                    return containsIgnoreCase(doc.getTitle(), query)
                            || containsIgnoreCase(doc.getDescription(), query)
                            || containsIgnoreCase(doc.getFileName(), query)
                            || containsIgnoreCase(doc.getCandidateName(), query);
                })
                .filter(doc -> categoryFilter == null || doc.getCategory() == categoryFilter)
                .filter(doc -> {
                    if (extFilter.isEmpty() || "svi".equals(extFilter)) {
                        return true;
                    }
                    String ext = doc.getFileExtension() == null ? "" : doc.getFileExtension().toLowerCase(Locale.ROOT);
                    if ("office".equals(extFilter)) {
                        return List.of("doc", "docx", "xls", "xlsx").contains(ext);
                    }
                    if ("slike".equals(extFilter)) {
                        return List.of("png", "jpg", "jpeg").contains(ext);
                    }
                    return ext.equals(extFilter);
                })
                .filter(doc -> visibilityFilter == null || doc.getVisibility() == visibilityFilter)
                .toList();
    }

    public DocumentSummary computeSummary(List<Document> documents) {
        if (documents == null || documents.isEmpty()) {
            return new DocumentSummary(0, 0, 0, 0);
        }
        int total = documents.size();
        int instructorVisible = 0;
        int adminOnly = 0;
        int pdfCount = 0;
        for (Document doc : documents) {
            if (doc.getVisibility() == DocumentVisibility.ADMIN_ONLY) {
                adminOnly++;
            } else {
                instructorVisible++;
            }
            if ("pdf".equalsIgnoreCase(doc.getFileExtension())) {
                pdfCount++;
            }
        }
        return new DocumentSummary(total, instructorVisible, adminOnly, pdfCount);
    }

    public Document addDocument(User currentUser,
                                String title,
                                String description,
                                DocumentCategory category,
                                DocumentVisibility visibility,
                                Integer candidateId,
                                Path sourceFile) throws IOException {
        requireActiveUser(currentUser);
        if (sourceFile == null || !Files.isRegularFile(sourceFile)) {
            throw new IllegalArgumentException("Odaberite valjanu datoteku s računara.");
        }

        String originalName = sourceFile.getFileName().toString();
        long size = Files.size(sourceFile);
        String error = DocumentValidator.validateNewDocument(
                title, description, category, visibility, originalName, size
        );
        if (error != null) {
            throw new IllegalArgumentException(error);
        }

        byte[] bytes = Files.readAllBytes(sourceFile);
        return saveBytesInternal(
                title.trim(),
                description == null ? "" : description.trim(),
                category,
                visibility,
                originalName,
                bytes,
                candidateId,
                null,
                currentUser.getUserId(),
                "MANUAL"
        );
    }

    /**
     * Trajno pohranjuje dokument pristigao putem e-maila (IMAP) u folder kandidata,
     * povezuje ga sa kandidatom i instruktorom te ažurira status u evidenciji kandidata.
     */
    public Document saveEmailAttachmentDocument(String title,
                                                String description,
                                                DocumentCategory category,
                                                String originalFileName,
                                                byte[] bytes,
                                                Candidate matchedCandidate,
                                                Integer triggeredByUserId) throws IOException {
        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException("Prilog e-maila je prazan.");
        }
        String error = DocumentValidator.validateNewDocument(
                title,
                description,
                category,
                DocumentVisibility.ALL_INSTRUCTORS,
                originalFileName,
                bytes.length
        );
        if (error != null) {
            throw new IllegalArgumentException(error);
        }

        Integer candId = matchedCandidate != null ? matchedCandidate.getCandidateId() : null;
        Integer instrId = matchedCandidate != null ? matchedCandidate.getInstructorId() : null;
        Document saved = saveBytesInternal(
                title.trim(),
                description == null ? "" : description.trim(),
                category,
                DocumentVisibility.ALL_INSTRUCTORS,
                originalFileName,
                bytes,
                candId,
                instrId,
                triggeredByUserId,
                "EMAIL_IMAP"
        );
        if (matchedCandidate != null) {
            saved.setCandidateName(matchedCandidate.getFirstName() + " " + matchedCandidate.getLastName());
            syncCandidateChecklistForCategory(candId, category, "Automatski zaprimljeno putem e-maila");
        }
        return saved;
    }

    private Document saveBytesInternal(String title,
                                     String description,
                                     DocumentCategory category,
                                     DocumentVisibility visibility,
                                     String originalName,
                                     byte[] bytes,
                                     Integer candidateId,
                                     Integer instructorId,
                                     Integer uploadedByUserId,
                                     String source) throws IOException {
        String safeName = DocumentValidator.sanitizeFileName(originalName);
        String extension = DocumentValidator.extractExtension(safeName);
        String storedPath = persistToDisk(safeName, bytes, candidateId);

        Document doc = new Document();
        doc.setTitle(title);
        doc.setDescription(description);
        doc.setCategory(category);
        doc.setVisibility(visibility);
        doc.setFileName(safeName);
        doc.setFileExtension(extension);
        doc.setMimeType(DocumentValidator.resolveMimeType(extension));
        doc.setFileSize(bytes.length);
        doc.setStoragePath(storedPath);
        doc.setFileData(bytes);
        doc.setCandidateId(candidateId);
        doc.setInstructorId(instructorId);
        doc.setSource(source);
        doc.setUploadedByUserId(uploadedByUserId);
        doc.setUploadedAt(LocalDateTime.now());
        doc.setUpdatedAt(LocalDateTime.now());

        int id = documentDAO.insert(doc);
        doc.setDocumentId(id);

        if (candidateId != null && "MANUAL".equals(source)) {
            syncCandidateChecklistForCategory(candidateId, category, "Ručno priložen dokument");
        }
        return doc;
    }

    private void syncCandidateChecklistForCategory(int candidateId, DocumentCategory category, String note) {
        try {
            if (category == DocumentCategory.LJEKARSKO_UVJERENJE) {
                documentDAO.markCandidateDocumentSubmitted(candidateId, "Ljekarsko uvjerenje", note);
            } else if (category == DocumentCategory.LICNI_DOKUMENTI) {
                documentDAO.markCandidateDocumentSubmitted(candidateId, "Lična karta", note);
            }
        } catch (Exception ignored) {
        }
    }

    public boolean updateDocument(User currentUser,
                                  Document existing,
                                  String title,
                                  String description,
                                  DocumentCategory category,
                                  DocumentVisibility visibility,
                                  Integer candidateId,
                                  Path replacementFile) throws IOException {
        requireActiveUser(currentUser);
        if (existing == null || existing.getDocumentId() <= 0) {
            throw new IllegalArgumentException("Odabrani dokument nije pronađen.");
        }
        if (!DocumentValidator.canViewDocument(currentUser, existing)) {
            throw new SecurityException("Nemate ovlaštenje za izmjenu ovog dokumenta.");
        }

        boolean replaceFile = replacementFile != null;
        if (replaceFile) {
            if (!Files.isRegularFile(replacementFile)) {
                throw new IllegalArgumentException("Zamjenska datoteka nije valjana.");
            }
            String originalName = replacementFile.getFileName().toString();
            long size = Files.size(replacementFile);
            String error = DocumentValidator.validateNewDocument(
                    title, description, category, visibility, originalName, size
            );
            if (error != null) {
                throw new IllegalArgumentException(error);
            }
            byte[] bytes = Files.readAllBytes(replacementFile);
            String safeName = DocumentValidator.sanitizeFileName(originalName);
            String extension = DocumentValidator.extractExtension(safeName);
            String storedPath = persistToDisk(safeName, bytes, candidateId);

            deleteStoredDiskFile(existing.getStoragePath());
            existing.setFileName(safeName);
            existing.setFileExtension(extension);
            existing.setMimeType(DocumentValidator.resolveMimeType(extension));
            existing.setFileSize(bytes.length);
            existing.setStoragePath(storedPath);
            existing.setFileData(bytes);
        } else {
            String error = DocumentValidator.validateMetadata(title, description, category, visibility);
            if (error != null) {
                throw new IllegalArgumentException(error);
            }
        }

        existing.setTitle(title.trim());
        existing.setDescription(description == null ? "" : description.trim());
        existing.setCategory(category);
        existing.setVisibility(visibility);
        existing.setCandidateId(candidateId);
        existing.setUpdatedAt(LocalDateTime.now());
        boolean updated = documentDAO.update(existing, replaceFile);
        if (updated && candidateId != null) {
            syncCandidateChecklistForCategory(candidateId, category, "Ažuriran dokument");
        }
        return updated;
    }

    public boolean deleteDocument(User currentUser, int documentId) {
        requireActiveUser(currentUser);
        Optional<Document> existing = documentDAO.findById(documentId);
        if (existing.isPresent() && !DocumentValidator.canViewDocument(currentUser, existing.get())) {
            throw new SecurityException("Nemate ovlaštenje za brisanje ovog dokumenta.");
        }
        boolean deleted = documentDAO.deleteById(documentId);
        if (deleted && existing.isPresent()) {
            deleteStoredDiskFile(existing.get().getStoragePath());
        }
        return deleted;
    }

    public Optional<Document> findCandidateMedicalDocument(int candidateId) {
        return documentDAO.findLatestByCandidateAndCategory(candidateId, DocumentCategory.LJEKARSKO_UVJERENJE);
    }

    public Map<Integer, Document> findMedicalDocumentsForCandidates(List<Integer> candidateIds) {
        return documentDAO.findLatestByCategoryForCandidates(DocumentCategory.LJEKARSKO_UVJERENJE, candidateIds);
    }

    public byte[] loadReadableBytes(User currentUser, Document document) throws IOException {
        if (!DocumentValidator.canViewDocument(currentUser, document)) {
            throw new SecurityException("Nemate ovlaštenje za pregled ili preuzimanje ovog dokumenta.");
        }
        Optional<byte[]> dbBytes = documentDAO.findFileBytesById(document.getDocumentId());
        if (dbBytes.isPresent()) {
            return dbBytes.get();
        }
        if (document.getStoragePath() != null && !document.getStoragePath().isBlank()) {
            Path resolved = resolveSafeStoragePath(document.getStoragePath());
            if (resolved != null && Files.isRegularFile(resolved)) {
                return Files.readAllBytes(resolved);
            }
        }
        return buildFallbackContentBytes(document);
    }

    public Path prepareTempFileForOpen(User currentUser, Document document) throws IOException {
        byte[] bytes = loadReadableBytes(currentUser, document);
        String safeName = DocumentValidator.sanitizeFileName(document.getFileName());
        Path tempDir = Files.createTempDirectory("drivedesk-doc-");
        Path tempFile = tempDir.resolve(safeName);
        Files.write(tempFile, bytes);
        tempFile.toFile().deleteOnExit();
        return tempFile;
    }

    /** Materializira dokument u projektu ako ga nema na disku i vraća trajnu lokalnu putanju. */
    public Path prepareFileForOpen(User currentUser, Document document) throws IOException {
        if (!DocumentValidator.canViewDocument(currentUser, document)) {
            throw new SecurityException("Nemate ovlaštenje za otvaranje ovog dokumenta.");
        }
        Path storedPath = document == null ? null : resolveSafeStoragePath(document.getStoragePath());
        if (storedPath != null && Files.isRegularFile(storedPath)) {
            return storedPath;
        }

        byte[] bytes = loadReadableBytes(currentUser, document);
        Files.createDirectories(storageDirectory);
        String safeName = DocumentValidator.sanitizeFileName(document.getFileName());
        String prefix = document.getDocumentId() > 0 ? "document_" + document.getDocumentId() + "_" : "document_";
        Path target = storageDirectory.resolve(prefix + safeName).normalize();
        if (!target.startsWith(storageDirectory)) {
            throw new SecurityException("Neispravna putanja dokumenta.");
        }
        if (!Files.isRegularFile(target)) Files.write(target, bytes);
        return target;
    }

    public void exportToDestination(User currentUser, Document document, Path destination) throws IOException {
        if (destination == null) {
            throw new IllegalArgumentException("Odredišna putanja nije odabrana.");
        }
        byte[] bytes = loadReadableBytes(currentUser, document);
        if (destination.getParent() != null) {
            Files.createDirectories(destination.getParent());
        }
        Files.write(destination, bytes);
    }

    public List<CandidateDocumentSummary> findCandidateDocumentsForUser(User currentUser, Integer instructorId) {
        if (currentUser == null || !currentUser.isActive()) {
            return List.of();
        }
        if (DocumentValidator.isAdmin(currentUser)) {
            return documentDAO.findCandidateDocumentSummaries(null);
        }
        if (instructorId == null) {
            return List.of();
        }
        return documentDAO.findCandidateDocumentSummaries(instructorId);
    }

    public void saveCandidateDocumentStates(User currentUser,
                                            int candidateId,
                                            List<CandidateDocumentItem> items,
                                            String note) {
        requireActiveUser(currentUser);
        documentDAO.saveCandidateDocumentStates(candidateId, items, note);
    }

    public void exportRepositoryCsv(List<Document> documents, Path destination) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("Naziv;Kategorija;Prava pristupa;Datoteka;Format;Velicina;Kandidat;Izvor;Datum\n");
        for (Document doc : documents) {
            sb.append(csv(doc.getTitle())).append(';')
              .append(csv(doc.getCategory() != null ? doc.getCategory().getDisplayName() : "")).append(';')
              .append(csv(doc.getVisibility() != null ? doc.getVisibility().getBadgeLabel() : "")).append(';')
              .append(csv(doc.getFileName())).append(';')
              .append(csv(doc.getFileExtension() != null ? doc.getFileExtension().toUpperCase(Locale.ROOT) : "")).append(';')
              .append(csv(doc.getFormattedSize())).append(';')
              .append(csv(doc.getCandidateName() != null ? doc.getCandidateName() : "Opći")).append(';')
              .append(csv(doc.getSource() != null ? doc.getSource() : "MANUAL")).append(';')
              .append(csv(doc.getUploadedAt() != null ? doc.getUploadedAt().format(TS_FMT) : ""))
              .append('\n');
        }
        Files.writeString(destination, sb.toString(), StandardCharsets.UTF_8);
    }

    private void requireActiveUser(User user) {
        if (!DocumentValidator.canManageDocuments(user)) {
            throw new SecurityException("Pristup odbijen: potreban je aktivan korisnički račun.");
        }
    }

    private String persistToDisk(String safeName, byte[] bytes, Integer candidateId) throws IOException {
        Path folder = candidateId != null && candidateId > 0
                ? storageDirectory.resolve("candidates").resolve("kandidat_" + candidateId).normalize()
                : storageDirectory;
        if (!folder.startsWith(storageDirectory)) {
            throw new SecurityException("Neispravna putanja foldera pohrane.");
        }
        Files.createDirectories(folder);
        String uniqueName = UUID.randomUUID() + "_" + safeName;
        Path target = folder.resolve(uniqueName).normalize();
        if (!target.startsWith(storageDirectory)) {
            throw new SecurityException("Neispravna putanja pohrane datoteke.");
        }
        Files.write(target, bytes);
        return target.toString();
    }

    private void deleteStoredDiskFile(String storagePath) {
        Path resolved = resolveSafeStoragePath(storagePath);
        if (resolved != null) {
            try {
                Files.deleteIfExists(resolved);
            } catch (IOException ignored) {
            }
        }
    }

    private Path resolveSafeStoragePath(String storagePath) {
        if (storagePath == null || storagePath.isBlank()) {
            return null;
        }
        Path candidate = Paths.get(storagePath).normalize();
        if (!candidate.startsWith(storageDirectory)) {
            return null;
        }
        return candidate;
    }

    private byte[] buildFallbackContentBytes(Document doc) {
        String ext = doc.getFileExtension() == null ? "pdf" : doc.getFileExtension().toLowerCase(Locale.ROOT);
        if ("pdf".equals(ext)) {
            return PdfDocumentGenerator.buildGenericDocumentPdf(
                    doc.getTitle(),
                    doc.getCategory() != null ? doc.getCategory().getDisplayName() : "DriveDesk Dokument",
                    doc.getDescription(),
                    doc.getUploadedAt() != null ? doc.getUploadedAt().toLocalDate() : LocalDate.now()
            );
        }
        String text = "DriveDesk Dokumentacija\n"
                + "Naziv: " + (doc.getTitle() == null ? "" : doc.getTitle()) + "\n"
                + "Kategorija: " + (doc.getCategory() != null ? doc.getCategory().getDisplayName() : "") + "\n"
                + "Opis: " + (doc.getDescription() == null ? "" : doc.getDescription()) + "\n";
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private String csv(String value) {
        String clean = value == null ? "" : value.replace("\"", "\"\"");
        return "\"" + clean + "\"";
    }

    private boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase(BS_LOCALE).contains(query);
    }
}
