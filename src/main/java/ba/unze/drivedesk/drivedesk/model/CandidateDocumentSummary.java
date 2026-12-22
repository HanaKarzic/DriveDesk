package ba.unze.drivedesk.drivedesk.model;

import java.util.ArrayList;
import java.util.List;

public class CandidateDocumentSummary {

    private int candidateId;
    private int instructorId;
    private String firstName;
    private String lastName;
    private String jmbg;
    private String note;
    private List<CandidateDocumentItem> items = new ArrayList<>();

    public int getCandidateId() {
        return candidateId;
    }

    public void setCandidateId(int candidateId) {
        this.candidateId = candidateId;
    }

    public int getInstructorId() {
        return instructorId;
    }

    public void setInstructorId(int instructorId) {
        this.instructorId = instructorId;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getFullName() {
        String f = firstName == null ? "" : firstName.trim();
        String l = lastName == null ? "" : lastName.trim();
        return (f + " " + l).trim();
    }

    public String getInitials() {
        String f = firstName != null && !firstName.isBlank() ? firstName.trim().substring(0, 1).toUpperCase() : "";
        String l = lastName != null && !lastName.isBlank() ? lastName.trim().substring(0, 1).toUpperCase() : "";
        String result = f + l;
        return result.isEmpty() ? "?" : result;
    }

    public String getJmbg() {
        return jmbg;
    }

    public void setJmbg(String jmbg) {
        this.jmbg = jmbg;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public List<CandidateDocumentItem> getItems() {
        return items;
    }

    public void setItems(List<CandidateDocumentItem> items) {
        this.items = items == null ? new ArrayList<>() : items;
    }

    public int getTotalCount() {
        return items.size();
    }

    public int getSubmittedCount() {
        return (int) items.stream().filter(CandidateDocumentItem::isSubmitted).count();
    }

    public int getMissingCount() {
        return Math.max(0, getTotalCount() - getSubmittedCount());
    }

    public boolean isComplete() {
        return !items.isEmpty() && getMissingCount() == 0;
    }
}
