
package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.dao.CandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.TrainingStatus;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

public class CandidateDialogController {

    private Runnable onClose;
    private Runnable onSave;

    private final CandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();

    private final Map<String, Integer> instructorIds = new HashMap<>();
    private final Map<String, Integer> categoryIds = new HashMap<>();

    private Candidate editingCandidate;
    private boolean editMode;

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
        loadInstructors();
        loadCategories();
    }

    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    public void setOnSave(Runnable onSave) {
        this.onSave = onSave;
    }

    private void loadInstructors() {
        instructorComboBox.getItems().clear();
        instructorIds.clear();

        for (Instructor instructor : instructorDAO.findAll()) {
            if (!instructor.isActive()) {
                continue;
            }

            String displayName = instructor.getFirstName() + " " + instructor.getLastName();

            instructorComboBox.getItems().add(displayName);
            instructorIds.put(displayName, instructor.getInstructorId());
        }
    }

    private void loadCategories() {
        categoryComboBox.getItems().setAll("A", "B", "C", "D");

        categoryIds.clear();
        categoryIds.put("A", 1);
        categoryIds.put("B", 2);
        categoryIds.put("C", 3);
        categoryIds.put("D", 4);
    }

    public void prepareNewCandidate() {
        editMode = false;
        editingCandidate = null;

        setReadOnly(false);

        dialogTitleLabel.setText("Novi kandidat");
        dialogSaveButton.setVisible(true);
        dialogSaveButton.setManaged(true);
        dialogSaveButton.setText("＋ Sačuvaj kandidata");

        clearFields();

        trainingStatusComboBox.setValue("Aktivan");
        theoryStatusComboBox.setValue("Nije počela");
        drivingStatusComboBox.setValue("Nije počela");
        documentsStatusComboBox.setValue("Nedostaju dokumenti");
        enrollmentDatePicker.setValue(LocalDate.now());
    }

    public void prepareEditCandidate(Candidate candidate) {
        if (candidate == null) {
            return;
        }

        editMode = true;
        editingCandidate = candidate;

        setReadOnly(false);
        populateCandidate(candidate);

        dialogTitleLabel.setText("Uredi kandidata");
        dialogSaveButton.setVisible(true);
        dialogSaveButton.setManaged(true);
        dialogSaveButton.setText("Sačuvaj promjene");
    }

    public void prepareDetailsCandidate(Candidate candidate) {
        if (candidate == null) {
            return;
        }

        editMode = false;
        editingCandidate = candidate;

        populateCandidate(candidate);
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
    }

    @FXML
    private void saveCandidate(ActionEvent event) {
        try {
            if (!validateFields()) {
                return;
            }

            Integer instructorId = instructorIds.get(instructorComboBox.getValue());
            Integer categoryId = categoryIds.get(categoryComboBox.getValue());

            if (instructorId == null || categoryId == null) {
                showError("Odaberite važećeg instruktora i kategoriju.");
                return;
            }

            Candidate candidate = editMode ? editingCandidate : new Candidate();

            candidate.setInstructorId(instructorId);
            candidate.setFirstName(firstNameField.getText().trim());
            candidate.setLastName(lastNameField.getText().trim());
            candidate.setJmbg(jmbgField.getText().trim());
            candidate.setDateOfBirth(birthDatePicker.getValue());
            candidate.setPhone(emptyToNull(phoneField.getText()));
            candidate.setEmail(emptyToNull(emailField.getText()));
            candidate.setAddress(emptyToNull(addressField.getText()));
            candidate.setTrainingStatus(displayToStatus(trainingStatusComboBox.getValue()));
            candidate.setTotalPrice(new BigDecimal(priceField.getText().trim()));

            if (editMode) {
                if (!candidateDAO.update(candidate)) {
                    showError("Kandidat nije pronađen ili nije moguće sačuvati izmjene.");
                    return;
                }
            } else {
                int generatedId = candidateDAO.insert(candidate);
                candidate.setCandidateId(generatedId);
            }

            candidateDAO.saveCandidateCategory(
                    candidate.getCandidateId(),
                    categoryId,
                    enrollmentDatePicker.getValue(),
                    displayToStatus(trainingStatusComboBox.getValue())
            );
            Alert successAlert = new Alert(Alert.AlertType.INFORMATION);
            successAlert.setTitle("Uspješno");
            successAlert.setHeaderText(null);
            successAlert.setContentText(
                    editMode
                            ? "Podaci o kandidatu su uspješno ažurirani."
                            : "Kandidat je uspješno dodan."
            );
            successAlert.showAndWait();
            if (onSave != null) {
                onSave.run();
            }

            closeDialog(event);

        } catch (NumberFormatException exception) {
            showError("Cijena mora biti ispravan broj.");
        } catch (Exception exception) {
            showError("Greška prilikom čuvanja kandidata: " + exception.getMessage());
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
        documentsStatusComboBox.setDisable(readOnly);
        trainingStatusComboBox.setDisable(readOnly);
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
}
