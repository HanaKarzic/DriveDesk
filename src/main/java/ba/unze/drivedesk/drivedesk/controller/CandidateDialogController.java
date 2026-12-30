
package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.dao.CandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.TrainingStatus;
import ba.unze.drivedesk.drivedesk.service.NotificationService;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import ba.unze.drivedesk.drivedesk.model.CandidateCategoryInfo;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentSummary;
import ba.unze.drivedesk.drivedesk.model.TrainingPhaseStatus;
import ba.unze.drivedesk.drivedesk.dao.DocumentDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLDocumentDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLExamDAO;

import javafx.scene.layout.VBox;
public class CandidateDialogController {

    private Runnable onClose;
    private Runnable onSave;

    private final CandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final NotificationService notificationService = new NotificationService();
    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();

    private final Map<String, Integer> instructorIds = new HashMap<>();
    private final Map<String, Integer> categoryIds = new HashMap<>();

    private Candidate editingCandidate;
    private boolean editMode;
    private final DocumentDAO documentDAO =
            new MySQLDocumentDAO();

    private final MySQLExamDAO categoryLookupDAO =
            new MySQLExamDAO();

    private final Map<String, CandidateCategoryInfo> existingCategories =
            new HashMap<>();

    private static final String NEW_ENROLLMENT = "Novi upis";

    @FXML
    private VBox existingCategoryBox;

    @FXML
    private ComboBox<String> existingCategoryComboBox;

    @FXML
    private ComboBox<String> categoryStatusComboBox;
    @FXML private Label dialogTitleLabel;
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField jmbgField;
    @FXML private TextField contractNumberField;
    @FXML private DatePicker birthDatePicker;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private TextField addressField;
    @FXML private ComboBox<String> categoryComboBox;
    @FXML private ComboBox<String> instructorComboBox;
    @FXML private DatePicker enrollmentDatePicker;
    @FXML private TextField priceField;
    @FXML private ComboBox<String> theoryStatusComboBox;
    @FXML private ComboBox<String> drivingStatusComboBox;
    @FXML private ComboBox<String> documentsStatusComboBox;
    @FXML private ComboBox<String> trainingStatusComboBox;
    @FXML private Button dialogSaveButton;
    @FXML private Button dialogCancelButton;

    @FXML
    public void initialize() {

        loadInstructors(null);
        loadCategories();

        categoryStatusComboBox.getItems().setAll(
                "Aktivan",
                "Završen",
                "Odustao"
        );

        theoryStatusComboBox.getItems().setAll(
                "Nije evidentirano",
                "Nije počela",
                "U toku",
                "Završena"
        );

        drivingStatusComboBox.getItems().setAll(
                "Nije evidentirano",
                "Nije počela",
                "U toku",
                "Završena"
        );

        documentsStatusComboBox.setDisable(true);

        existingCategoryComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        populateSelectedCategory(newValue)
        );
    }

    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    public void setOnSave(Runnable onSave) {
        this.onSave = onSave;
    }

    private void loadInstructors(Integer currentInstructorId) {

        instructorComboBox.getItems().clear();
        instructorIds.clear();

        for (Instructor instructor : instructorDAO.findAll()) {

            boolean currentInstructor =
                    currentInstructorId != null
                            && instructor.getInstructorId()
                            == currentInstructorId;

            if (!instructor.isActive() && !currentInstructor) {
                continue;
            }

            String displayName =
                    instructor.getFirstName()
                            + " "
                            + instructor.getLastName()
                            + " (#"
                            + instructor.getInstructorId()
                            + ")";

            if (!instructor.isActive()) {
                displayName += " - deaktiviran";
            }

            instructorComboBox.getItems().add(displayName);

            instructorIds.put(
                    displayName,
                    instructor.getInstructorId()
            );
        }
    }

    private void loadCategories() {

        categoryComboBox.getItems().clear();
        categoryIds.clear();

        for (var category : categoryLookupDAO.findAllCategories()) {

            categoryComboBox.getItems().add(
                    category.categoryCode()
            );

            categoryIds.put(
                    category.categoryCode(),
                    category.categoryId()
            );
        }
    }

    public void prepareNewCandidate() {

        editMode = false;
        editingCandidate = null;

        loadInstructors(null);
        loadCategories();

        existingCategories.clear();

        existingCategoryBox.setVisible(false);
        existingCategoryBox.setManaged(false);

        existingCategoryComboBox.getItems().clear();

        clearFields();
        setReadOnly(false);

        dialogTitleLabel.setText("Novi kandidat");

        dialogSaveButton.setVisible(true);
        dialogSaveButton.setManaged(true);
        dialogSaveButton.setText("＋ Sačuvaj kandidata");

        dialogCancelButton.setText("Odustani");

        trainingStatusComboBox.setValue("Aktivan");
        categoryStatusComboBox.setValue("Aktivan");

        theoryStatusComboBox.setValue("Nije počela");
        drivingStatusComboBox.setValue("Nije počela");

        documentsStatusComboBox.setValue(
                "Nedostaju dokumenti"
        );

        enrollmentDatePicker.setValue(LocalDate.now());
    }

    public void prepareEditCandidate(Candidate candidate) {

        if (candidate == null || candidate.isArchived()) {
            return;
        }

        editMode = true;
        editingCandidate = candidate;

        loadInstructors(candidate.getInstructorId());
        loadCategories();

        setReadOnly(false);
        populateCandidate(candidate);

        loadExistingCategories(candidate, true);

        dialogTitleLabel.setText("Uredi kandidata");

        dialogSaveButton.setVisible(true);
        dialogSaveButton.setManaged(true);
        dialogSaveButton.setText("Sačuvaj promjene");

        dialogCancelButton.setText("Odustani");
    }

    public void prepareDetailsCandidate(Candidate candidate) {

        if (candidate == null) {
            return;
        }

        editMode = false;
        editingCandidate = candidate;

        loadInstructors(candidate.getInstructorId());
        loadCategories();

        populateCandidate(candidate);

        loadExistingCategories(candidate, false);

        setReadOnly(true);

        dialogTitleLabel.setText("Detalji kandidata");

        dialogSaveButton.setVisible(false);
        dialogSaveButton.setManaged(false);

        dialogCancelButton.setText("Zatvori");
    }

    private void populateCandidate(Candidate candidate) {
        firstNameField.setText(candidate.getFirstName());
        lastNameField.setText(candidate.getLastName());
        jmbgField.setText(candidate.getJmbg());
        birthDatePicker.setValue(candidate.getDateOfBirth());
        phoneField.setText(candidate.getPhone());
        emailField.setText(candidate.getEmail());
        addressField.setText(candidate.getAddress());

        priceField.setText(
                candidate.getTotalPrice() == null
                        ? "0"
                        : candidate.getTotalPrice().toPlainString()
        );

        trainingStatusComboBox.setValue(
                statusToDisplay(candidate.getTrainingStatus())
        );

        instructorComboBox.setValue(
                instructorIds.entrySet().stream()
                        .filter(entry -> entry.getValue() == candidate.getInstructorId())
                        .map(Map.Entry::getKey)
                        .findFirst()
                        .orElse(null)
        );
        contractNumberField.setText(
                candidate.getContractNumber()
        );

        theoryStatusComboBox.setValue(
                TrainingPhaseStatus.display(
                        candidate.getTheoryStatus()
                )
        );

        drivingStatusComboBox.setValue(
                TrainingPhaseStatus.display(
                        candidate.getDrivingStatus()
                )
        );

        boolean documentsComplete =
                documentDAO.findCandidateDocumentSummaries(null)
                        .stream()
                        .filter(summary ->
                                summary.getCandidateId()
                                        == candidate.getCandidateId())
                        .findFirst()
                        .map(CandidateDocumentSummary::isComplete)
                        .orElse(false);

        documentsStatusComboBox.setValue(
                documentsComplete
                        ? "Kompletna"
                        : "Nedostaju dokumenti"
        );
    }

    @FXML
    private void saveCandidate(ActionEvent event) {

        try {

            if (!validateFields()) {
                return;
            }

            Integer instructorId =
                    instructorIds.get(
                            instructorComboBox.getValue()
                    );

            Integer categoryId =
                    categoryIds.get(
                            categoryComboBox.getValue()
                    );

            if (instructorId == null || categoryId == null) {

                showError(
                        "Odaberite važećeg instruktora i kategoriju."
                );

                return;
            }

            CandidateCategoryInfo originalCategory = editMode
                    ? existingCategories.get(
                    existingCategoryComboBox.getValue()
            )
                    : null;

            Integer originalCategoryId =
                    originalCategory == null
                            ? null
                            : originalCategory.categoryId();

            if (editMode) {

                CandidateCategoryInfo targetCategory =
                        existingCategories.get(
                                categoryComboBox.getValue()
                        );

                if (targetCategory != null
                        && !Integer.valueOf(targetCategory.categoryId())
                        .equals(originalCategoryId)) {

                    showError(
                            "Kandidat već ima upis za tu kategoriju. "
                                    + "Odaberite postojeći upis za uređivanje."
                    );

                    return;
                }
            }

            // Kreiramo novi objekat sa podacima iz forme.
            Candidate candidate = new Candidate();

            if (editMode) {
                candidate.setCandidateId(
                        editingCandidate.getCandidateId()
                );
            }

            candidate.setInstructorId(instructorId);

            candidate.setFirstName(
                    firstNameField.getText().trim()
            );

            candidate.setLastName(
                    lastNameField.getText().trim()
            );

            candidate.setJmbg(
                    jmbgField.getText().trim()
            );

            candidate.setContractNumber(
                    emptyToNull(contractNumberField.getText())
            );

            candidate.setDateOfBirth(
                    birthDatePicker.getValue()
            );

            candidate.setPhone(
                    emptyToNull(phoneField.getText())
            );

            candidate.setEmail(
                    emptyToNull(emailField.getText())
            );

            candidate.setAddress(
                    emptyToNull(addressField.getText())
            );

            candidate.setTrainingStatus(
                    displayToStatus(
                            trainingStatusComboBox.getValue()
                    )
            );

            candidate.setTheoryStatus(
                    TrainingPhaseStatus.fromDisplay(
                            theoryStatusComboBox.getValue()
                    )
            );

            candidate.setDrivingStatus(
                    TrainingPhaseStatus.fromDisplay(
                            drivingStatusComboBox.getValue()
                    )
            );

            candidate.setTotalPrice(
                    new BigDecimal(priceField.getText().trim())
            );

            Integer previousInstructorId = editMode ? editingCandidate.getInstructorId() : null;
            int savedCandidateId = candidateDAO.saveWithCategory(
                    candidate,
                    originalCategoryId,
                    categoryId,
                    enrollmentDatePicker.getValue(),
                    displayToStatus(
                            categoryStatusComboBox.getValue()
                    )
            );

            candidate.setCandidateId(savedCandidateId);
            String notificationWarning = "";
            if (previousInstructorId == null || previousInstructorId.intValue() != instructorId.intValue()) {
                try {
                    var recipient = instructorDAO.findById(instructorId);
                    if (recipient.isPresent() && recipient.get().isActive()) {
                        int notificationId = notificationService.notifyCandidateAssigned(
                                UserSession.getCurrentUser(), candidate, recipient.get(),
                                categoryComboBox.getValue(), editMode);
                        if (notificationId <= 0) {
                            notificationWarning = "\nObavijest nije poslana; podaci kandidata su sačuvani.";
                        }
                    }
                } catch (RuntimeException ex) {
                    notificationWarning = "\nObavijest nije poslana; podaci kandidata su sačuvani.";
                    ex.printStackTrace();
                }
            }

            Alert successAlert =
                    new Alert(Alert.AlertType.INFORMATION);

            successAlert.setTitle("Uspješno");
            successAlert.setHeaderText(null);

            successAlert.setContentText(
                    (editMode
                            ? "Podaci o kandidatu su uspješno ažurirani."
                            : "Kandidat je uspješno dodan.") + notificationWarning
            );

            successAlert.showAndWait();

            if (onSave != null) {
                onSave.run();
            }

            closeDialog(event);

        } catch (NumberFormatException exception) {

            showError("Cijena mora biti ispravan broj.");

        } catch (Exception exception) {

            showError(
                    "Greška prilikom čuvanja kandidata: "
                            + exception.getMessage()
            );
        }
    }

    private boolean validateFields() {
        if (isBlank(firstNameField.getText())
                || isBlank(lastNameField.getText())
                || isBlank(jmbgField.getText())) {
            showError("Ime, prezime i JMBG su obavezni.");
            return false;
        }

        if (!jmbgField.getText().trim().matches("\\d{13}")) {
            showError("JMBG mora sadržavati tačno 13 cifara.");
            return false;
        }

        if (instructorComboBox.getValue() == null
                || categoryComboBox.getValue() == null) {
            showError("Odaberite instruktora i kategoriju.");
            return false;
        }

        if (enrollmentDatePicker.getValue() == null) {
            showError("Datum upisa je obavezan.");
            return false;
        }

        try {
            BigDecimal price = new BigDecimal(priceField.getText().trim());
            if (price.compareTo(BigDecimal.ZERO) < 0) {
                showError("Cijena ne može biti negativna.");
                return false;
            }
        } catch (Exception exception) {
            showError("Unesite ispravnu cijenu.");
            return false;
        }
        if (categoryStatusComboBox.getValue() == null) {

            showError("Odaberite status kategorije.");

            return false;
        }

        if (contractNumberField.getText() != null
                && contractNumberField.getText().trim().length() > 50) {

            showError(
                    "Broj ugovora ne može imati više od 50 znakova."
            );

            return false;
        }
        return true;
    }

    private void clearFields() {
        firstNameField.clear();
        lastNameField.clear();
        jmbgField.clear();
        contractNumberField.clear();
        birthDatePicker.setValue(null);
        phoneField.clear();
        emailField.clear();
        addressField.clear();
        categoryComboBox.setValue(null);
        instructorComboBox.setValue(null);
        enrollmentDatePicker.setValue(LocalDate.now());
        priceField.setText("0");
    }

    private void setReadOnly(boolean readOnly) {

        firstNameField.setEditable(!readOnly);
        lastNameField.setEditable(!readOnly);
        jmbgField.setEditable(!readOnly);
        contractNumberField.setEditable(!readOnly);

        birthDatePicker.setDisable(readOnly);

        phoneField.setEditable(!readOnly);
        emailField.setEditable(!readOnly);
        addressField.setEditable(!readOnly);

        categoryComboBox.setDisable(readOnly);
        instructorComboBox.setDisable(readOnly);
        enrollmentDatePicker.setDisable(readOnly);
        priceField.setEditable(!readOnly);

        theoryStatusComboBox.setDisable(readOnly);
        drivingStatusComboBox.setDisable(readOnly);
        trainingStatusComboBox.setDisable(readOnly);
        categoryStatusComboBox.setDisable(readOnly);

        // Jedino je dokumentacija uvijek onemogućena.
        documentsStatusComboBox.setDisable(true);
    }

    private TrainingStatus displayToStatus(String value) {
        return switch (value) {
            case "Završen" -> TrainingStatus.COMPLETED;
            case "Odustao" -> TrainingStatus.DROPPED;
            default -> TrainingStatus.ACTIVE;
        };
    }

    private String statusToDisplay(TrainingStatus status) {
        if (status == null) {
            return "Aktivan";
        }

        return switch (status) {
            case COMPLETED -> "Završen";
            case DROPPED -> "Odustao";
            default -> "Aktivan";
        };
    }

    private String emptyToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private void showError(String message) {
        javafx.scene.control.Alert alert =
                new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
        alert.setTitle("Greška");
        alert.setHeaderText("Provjerite unesene podatke");
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    private void closeDialog(ActionEvent event) {
        if (onClose != null) {
            onClose.run();
        }
    }

    private void loadExistingCategories(
            Candidate candidate,
            boolean allowNewEnrollment
    ) {

        existingCategories.clear();

        for (CandidateCategoryInfo info
                : candidateDAO.findAllCandidateCategories()) {

            if (info.candidateId() == candidate.getCandidateId()) {

                existingCategories.put(
                        info.categoryCode(),
                        info
                );
            }
        }

        existingCategoryBox.setVisible(true);
        existingCategoryBox.setManaged(true);

        existingCategoryComboBox.getItems().setAll(
                existingCategories.keySet()
                        .stream()
                        .sorted()
                        .toList()
        );

        if (allowNewEnrollment) {

            existingCategoryComboBox
                    .getItems()
                    .add(NEW_ENROLLMENT);
        }

        if (existingCategoryComboBox.getItems().isEmpty()) {

            existingCategoryComboBox.setValue(null);

        } else {

            existingCategoryComboBox
                    .getSelectionModel()
                    .selectFirst();
        }

        populateSelectedCategory(
                existingCategoryComboBox.getValue()
        );
    }
    private void populateSelectedCategory(String selected) {

        CandidateCategoryInfo info =
                existingCategories.get(selected);

        if (info == null) {

            categoryComboBox.setValue(null);

            enrollmentDatePicker.setValue(
                    NEW_ENROLLMENT.equals(selected)
                            ? LocalDate.now()
                            : null
            );

            categoryStatusComboBox.setValue(
                    NEW_ENROLLMENT.equals(selected)
                            ? "Aktivan"
                            : null
            );

            return;
        }

        categoryComboBox.setValue(
                info.categoryCode()
        );

        enrollmentDatePicker.setValue(
                info.enrollmentDate()
        );

        categoryStatusComboBox.setValue(
                statusToDisplay(info.status())
        );
    }
}
