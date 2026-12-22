package ba.unze.drivedesk.drivedesk.model;

import java.time.LocalDate;

public class CandidateDocumentItem {

    private int documentTypeId;
    private String documentName;
    private boolean submitted;
    private LocalDate submissionDate;

    public CandidateDocumentItem() {
    }

    public CandidateDocumentItem(int documentTypeId, String documentName,
                                 boolean submitted, LocalDate submissionDate) {
        this.documentTypeId = documentTypeId;
        this.documentName = documentName;
        this.submitted = submitted;
        this.submissionDate = submissionDate;
    }

    public int getDocumentTypeId() {
        return documentTypeId;
    }

    public void setDocumentTypeId(int documentTypeId) {
        this.documentTypeId = documentTypeId;
    }

    public String getDocumentName() {
        return documentName;
    }

    public void setDocumentName(String documentName) {
        this.documentName = documentName;
    }

    public boolean isSubmitted() {
        return submitted;
    }

    public void setSubmitted(boolean submitted) {
        this.submitted = submitted;
    }

    public LocalDate getSubmissionDate() {
        return submissionDate;
    }

    public void setSubmissionDate(LocalDate submissionDate) {
        this.submissionDate = submissionDate;
    }
}
