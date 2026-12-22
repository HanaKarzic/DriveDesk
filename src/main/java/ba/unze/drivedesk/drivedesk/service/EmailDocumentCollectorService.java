package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.dao.CandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.DocumentDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLDocumentDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Document;
import ba.unze.drivedesk.drivedesk.model.DocumentCategory;
import ba.unze.drivedesk.drivedesk.model.ImapSettings;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.validation.DocumentValidator;
import jakarta.mail.Address;
import jakarta.mail.BodyPart;
import jakarta.mail.Flags;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeUtility;
import jakarta.mail.search.FlagTerm;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;

/**
 * Servis za automatsko prikupljanje i klasifikaciju dokumenata kandidata pristiglih putem IMAP e-maila.
 */
public class EmailDocumentCollectorService {

    private static final Set<String> SUPPORTED_EMAIL_EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png", "docx");

    public record EmailAttachment(String fileName, byte[] bytes) {
    }

    public record CollectedDocumentResult(
            Document document,
            Candidate matchedCandidate,
            String senderEmail,
            String subject
    ) {
        public String toToastMessage() {
            String title = document.getTitle();
            String category = document.getCategory() != null
                    ? document.getCategory().getDisplayName()
                    : "Dokumentacija kandidata";
            String candidateLabel = matchedCandidate != null
                    ? matchedCandidate.getFirstName() + " " + matchedCandidate.getLastName()
                    : (senderEmail != null && !senderEmail.isBlank() ? senderEmail : "Nepoznat pošiljalac");
            return "Novi dokument automatski pohranjen: " + title
                    + " - Kategorija: " + category
                    + " (Kandidat: " + candidateLabel + ")";
        }
    }

    private final DocumentDAO documentDAO;
    private final CandidateDAO candidateDAO;
    private final DocumentService documentService;

    public EmailDocumentCollectorService() {
        this(new MySQLDocumentDAO(), new MySQLCandidateDAO(), new DocumentService());
    }

    public EmailDocumentCollectorService(DocumentDAO documentDAO,
                                         CandidateDAO candidateDAO,
                                         DocumentService documentService) {
        this.documentDAO = Objects.requireNonNull(documentDAO);
        this.candidateDAO = Objects.requireNonNull(candidateDAO);
        this.documentService = Objects.requireNonNull(documentService);
    }

    public static DocumentCategory classifyCategory(String subject, String fileName) {
        String combined = normalizeForMatch((subject == null ? "" : subject) + " " + (fileName == null ? "" : fileName));
        if (combined.contains("ljekarsko")) {
            return DocumentCategory.LJEKARSKO_UVJERENJE;
        }
        if (combined.contains("prva pomoc")) {
            return DocumentCategory.PRVA_POMOC;
        }
        if (combined.contains("licna") || combined.contains("cips")) {
            return DocumentCategory.LICNI_DOKUMENTI;
        }
        return DocumentCategory.DOKUMENTACIJA_KANDIDATA;
    }

    public static Optional<Candidate> matchCandidate(String senderEmail,
                                                     String subject,
                                                     String bodyText,
                                                     List<Candidate> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return Optional.empty();
        }
        String cleanSender = senderEmail == null ? "" : senderEmail.trim().toLowerCase(Locale.ROOT);
        if (!cleanSender.isEmpty()) {
            for (Candidate c : candidates) {
                if (c.getEmail() != null && c.getEmail().trim().equalsIgnoreCase(cleanSender)) {
                    return Optional.of(c);
                }
            }
        }

        String haystack = normalizeForMatch((subject == null ? "" : subject) + " " + (bodyText == null ? "" : bodyText));
        if (haystack.isBlank()) {
            return Optional.empty();
        }

        for (Candidate c : candidates) {
            if (c.getJmbg() != null && !c.getJmbg().isBlank() && haystack.contains(c.getJmbg().trim())) {
                return Optional.of(c);
            }
            String first = normalizeForMatch(c.getFirstName());
            String last = normalizeForMatch(c.getLastName());
            if (!first.isEmpty() && !last.isEmpty()) {
                String fullForward = first + " " + last;
                String fullReverse = last + " " + first;
                if (haystack.contains(fullForward) || haystack.contains(fullReverse)) {
                    return Optional.of(c);
                }
            }
        }
        return Optional.empty();
    }

    public static boolean isSupportedAttachment(String fileName) {
        String ext = DocumentValidator.extractExtension(fileName);
        return SUPPORTED_EMAIL_EXTENSIONS.contains(ext);
    }

    public List<CollectedDocumentResult> collectUnreadDocuments(User triggeredBy, ImapSettings settings)
            throws MessagingException, IOException {
        if (settings == null || !settings.isConfigured()) {
            throw new IllegalStateException("IMAP kredencijali nisu podešeni. Otvorite IMAP postavke.");
        }

        List<Candidate> candidates = candidateDAO.findAll();
        List<CollectedDocumentResult> results = new ArrayList<>();

        Properties props = new Properties();
        String protocol = settings.isUseSsl() ? "imaps" : "imap";
        props.put("mail.store.protocol", protocol);
        props.put("mail." + protocol + ".host", settings.getHost());
        props.put("mail." + protocol + ".port", String.valueOf(settings.getPort()));
        props.put("mail." + protocol + ".connectiontimeout", "10000");
        props.put("mail." + protocol + ".timeout", "15000");
        if (settings.isUseSsl()) {
            props.put("mail.imaps.ssl.enable", "true");
        }

        Session session = Session.getInstance(props);
        try (Store store = session.getStore(protocol)) {
            store.connect(settings.getHost(), settings.getPort(), settings.getEmail(), settings.getAppPassword());
            try (Folder inbox = store.getFolder("INBOX")) {
                inbox.open(Folder.READ_WRITE);
                Message[] unreadMessages = inbox.search(new FlagTerm(new Flags(Flags.Flag.SEEN), false));
                for (Message message : unreadMessages) {
                    String uid = resolveMessageUid(message);
                    if (documentDAO.isEmailProcessed(uid)) {
                        message.setFlag(Flags.Flag.SEEN, true);
                        continue;
                    }

                    String sender = extractSenderEmail(message);
                    String subject = message.getSubject() != null ? message.getSubject().trim() : "";
                    StringBuilder bodyBuilder = new StringBuilder();
                    List<EmailAttachment> attachments = new ArrayList<>();
                    extractContentAndAttachments(message, bodyBuilder, attachments);

                    List<CollectedDocumentResult> savedFromEmail = processIncomingEmail(
                            uid,
                            sender,
                            subject,
                            bodyBuilder.toString(),
                            attachments,
                            candidates,
                            triggeredBy != null ? triggeredBy.getUserId() : null
                    );
                    results.addAll(savedFromEmail);
                    message.setFlag(Flags.Flag.SEEN, true);
                }
            }
        }
        return results;
    }

    public List<CollectedDocumentResult> processIncomingEmail(String messageUid,
                                                              String senderEmail,
                                                              String subject,
                                                              String bodyText,
                                                              List<EmailAttachment> attachments,
                                                              List<Candidate> candidates,
                                                              Integer triggeredByUserId) throws IOException {
        if (messageUid != null && !messageUid.isBlank() && documentDAO.isEmailProcessed(messageUid)) {
            return List.of();
        }
        List<CollectedDocumentResult> savedList = new ArrayList<>();
        if (attachments == null || attachments.isEmpty()) {
            return savedList;
        }

        Optional<Candidate> matched = matchCandidate(senderEmail, subject, bodyText, candidates);
        int savedCount = 0;

        for (EmailAttachment attachment : attachments) {
            if (attachment == null || !isSupportedAttachment(attachment.fileName())) {
                continue;
            }
            byte[] bytes = attachment.bytes();
            if (bytes == null || bytes.length == 0 || bytes.length > DocumentValidator.MAX_FILE_SIZE_BYTES) {
                continue;
            }
            DocumentCategory category = classifyCategory(subject, attachment.fileName());
            String docTitle = buildDocumentTitle(category, attachment.fileName(), matched.orElse(null));
            String description = "Automatski zaprimljeno putem e-maila od: "
                    + (senderEmail == null || senderEmail.isBlank() ? "nepoznat" : senderEmail)
                    + (subject != null && !subject.isBlank() ? " | Naslov: " + subject : "");

            Document saved = documentService.saveEmailAttachmentDocument(
                    docTitle,
                    description,
                    category,
                    attachment.fileName(),
                    bytes,
                    matched.orElse(null),
                    triggeredByUserId
            );
            savedCount++;
            savedList.add(new CollectedDocumentResult(saved, matched.orElse(null), senderEmail, subject));
        }

        if (messageUid != null && !messageUid.isBlank()) {
            documentDAO.markEmailProcessed(messageUid, senderEmail, subject, savedCount);
        }
        return savedList;
    }

    private String buildDocumentTitle(DocumentCategory category, String fileName, Candidate candidate) {
        String base = fileName;
        int dot = base.lastIndexOf('.');
        if (dot > 0) {
            base = base.substring(0, dot);
        }
        base = base.replace('_', ' ').replace('-', ' ').trim();
        String prefix = category != null ? category.getDisplayName() : "Dokument";
        if (candidate != null) {
            return prefix + " — " + candidate.getFirstName() + " " + candidate.getLastName();
        }
        return base.isBlank() ? prefix : base;
    }

    private void extractContentAndAttachments(Part part,
                                              StringBuilder bodyText,
                                              List<EmailAttachment> attachments)
            throws MessagingException, IOException {
        if (part.isMimeType("text/plain") && !Part.ATTACHMENT.equalsIgnoreCase(part.getDisposition())) {
            Object content = part.getContent();
            if (content != null) {
                bodyText.append(content).append('\n');
            }
            return;
        }
        if (part.isMimeType("multipart/*")) {
            Multipart multipart = (Multipart) part.getContent();
            for (int i = 0; i < multipart.getCount(); i++) {
                BodyPart bodyPart = multipart.getBodyPart(i);
                extractContentAndAttachments(bodyPart, bodyText, attachments);
            }
            return;
        }
        String rawFileName = part.getFileName();
        String disposition = part.getDisposition();
        if (rawFileName != null || Part.ATTACHMENT.equalsIgnoreCase(disposition)) {
            String decodedName = rawFileName != null ? MimeUtility.decodeText(rawFileName) : "prilog.pdf";
            if (isSupportedAttachment(decodedName)) {
                byte[] bytes = readAllBytes(part.getInputStream());
                attachments.add(new EmailAttachment(decodedName, bytes));
            }
        }
    }

    private byte[] readAllBytes(InputStream is) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int read;
        while ((read = is.read(chunk)) != -1) {
            buffer.write(chunk, 0, read);
            if (buffer.size() > DocumentValidator.MAX_FILE_SIZE_BYTES + 1024) {
                break;
            }
        }
        return buffer.toByteArray();
    }

    private String resolveMessageUid(Message message) throws MessagingException {
        String[] header = message.getHeader("Message-ID");
        if (header != null && header.length > 0 && header[0] != null && !header[0].isBlank()) {
            return header[0].trim();
        }
        return "msg-" + message.getMessageNumber() + "-" + (message.getSentDate() != null ? message.getSentDate().getTime() : 0L);
    }

    private String extractSenderEmail(Message message) throws MessagingException {
        Address[] from = message.getFrom();
        if (from == null || from.length == 0) {
            return "";
        }
        if (from[0] instanceof InternetAddress ia) {
            return ia.getAddress() != null ? ia.getAddress().trim() : "";
        }
        return from[0].toString().trim();
    }

    public static String normalizeForMatch(String input) {
        if (input == null || input.isBlank()) {
            return "";
        }
        String replaced = input
                .replace("đ", "d").replace("Đ", "d")
                .replace("č", "c").replace("Č", "c")
                .replace("ć", "c").replace("Ć", "c")
                .replace("š", "s").replace("Š", "s")
                .replace("ž", "z").replace("Ž", "z");
        String decomposed = Normalizer.normalize(replaced, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .toLowerCase(Locale.ROOT)
                .trim();
    }
}
