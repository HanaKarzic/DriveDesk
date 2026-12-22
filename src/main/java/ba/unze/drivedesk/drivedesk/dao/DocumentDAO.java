package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.model.CandidateDocumentItem;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentSummary;
import ba.unze.drivedesk.drivedesk.model.Document;
import ba.unze.drivedesk.drivedesk.model.DocumentCategory;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface DocumentDAO {

    List<Document> findAll(boolean includeAdminOnly);

    Optional<Document> findById(int documentId);

    Optional<byte[]> findFileBytesById(int documentId);

    boolean existsByTitle(String title);

    int deleteSeedByTitles(List<String> titles);

    Optional<Document> findLatestByCandidateAndCategory(int candidateId, DocumentCategory category);

    Map<Integer, Document> findLatestByCategoryForCandidates(DocumentCategory category, List<Integer> candidateIds);

    int insert(Document document);

    boolean update(Document document, boolean replaceFile);

    boolean deleteById(int documentId);

    List<CandidateDocumentSummary> findCandidateDocumentSummaries(Integer instructorIdFilter);

    void saveCandidateDocumentStates(int candidateId, List<CandidateDocumentItem> items, String note);

    void markCandidateDocumentSubmitted(int candidateId, String documentTypeName, String note);

    boolean isEmailProcessed(String messageUid);

    void markEmailProcessed(String messageUid, String senderEmail, String subject, int documentsSaved);
}
