package ba.unze.drivedesk.drivedesk.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.CandidateCategoryInfo;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.TrainingPhaseStatus;
import ba.unze.drivedesk.drivedesk.model.TrainingStatus;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
/** Design-only candidate form for the instructor's candidate page. */
public class InstructorCandidateDialogController {
    @FXML private VBox dialogRoot;
    @FXML private Label dialogTitleLabel;
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField jmbgField;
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
    @FXML private Label dialogSubtitleLabel;

    @FXML private TextField contractNumberField;

    private final Map<String, CandidateCategoryInfo>
            displayedCategories = new LinkedHashMap<>();
    private Runnable onClose = () -> {};

    @FXML
    private void initialize() {

        prepareNewCandidate();

        categoryComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) -> {

                    CandidateCategoryInfo info =
                            displayedCategories.get(newValue);

                    if (info != null) {

                        enrollmentDatePicker.setValue(
                                info.enrollmentDate()
                        );
                    }
                }
        );
    }
    public void setOnClose(Runnable onClose) {
        this.onClose = onClose == null ? () -> {} : onClose;
    }

    public void prepareNewCandidate() {
        dialogTitleLabel.setText("Novi kandidat");
        dialogSaveButton.setText("＋  Sačuvaj kandidata");
        dialogSaveButton.setVisible(true);
        dialogSaveButton.setManaged(true);
        dialogCancelButton.setText("Odustani");
        firstNameField.clear();
        lastNameField.clear();
        jmbgField.clear();
        birthDatePicker.setValue(null);
        phoneField.clear();
        emailField.clear();
        addressField.clear();
        if (categoryComboBox.getItems().contains("B")) categoryComboBox.setValue("B");
        if (!instructorComboBox.getItems().isEmpty()) instructorComboBox.getSelectionModel().selectFirst();
        enrollmentDatePicker.setValue(LocalDate.now());
        priceField.clear();
        theoryStatusComboBox.setValue("Nije počela");
        drivingStatusComboBox.setValue("Nije počela");
        documentsStatusComboBox.setValue("Nedostaju dokumenti");
        trainingStatusComboBox.setValue("Aktivan");
    }

    @FXML
    private void closeDialog() {
        onClose.run();
    }

    @FXML
    private void saveCandidate() {
        PopupSuccessFeedback.show(dialogRoot,
                "Forma je spremna",
                "Dizajn unosa je prikazan; podaci nisu sačuvani.",
                onClose);
    }
    public void prepareDetailsCandidate(
            Candidate candidate,
            Instructor instructor,
            List<CandidateCategoryInfo> categories,
            String documentsStatus
    ) {

        dialogTitleLabel.setText("Detalji kandidata");

        dialogSubtitleLabel.setText(
                "Pregled podataka dodijeljenog kandidata"
        );

        firstNameField.setText(candidate.getFirstName());

        lastNameField.setText(candidate.getLastName());

        jmbgField.setText(candidate.getJmbg());

        contractNumberField.setText(
                candidate.getContractNumber()
        );

        birthDatePicker.setValue(
                candidate.getDateOfBirth()
        );

        phoneField.setText(candidate.getPhone());

        emailField.setText(candidate.getEmail());

        addressField.setText(candidate.getAddress());

        priceField.setText(
                candidate.getTotalPrice() == null
                        ? ""
                        : candidate.getTotalPrice().toPlainString()
        );

        String instructorName =
                instructor.getFirstName()
                        + " "
                        + instructor.getLastName();

        instructorComboBox.getItems().setAll(instructorName);

        instructorComboBox.setValue(instructorName);

        // Popunjavanje kategorija kandidata.
        displayedCategories.clear();

        for (CandidateCategoryInfo info : categories) {

            String label =
                    info.categoryCode()
                            + " — "
                            + statusToDisplay(info.status());

            displayedCategories.put(label, info);
        }

        categoryComboBox.getItems().setAll(
                displayedCategories.keySet()
        );

        if (displayedCategories.isEmpty()) {

            categoryComboBox.setValue(null);

            enrollmentDatePicker.setValue(null);

        } else {

            categoryComboBox.getSelectionModel().selectFirst();

            CandidateCategoryInfo selected =
                    displayedCategories.get(
                            categoryComboBox.getValue()
                    );

            enrollmentDatePicker.setValue(
                    selected.enrollmentDate()
            );
        }

        theoryStatusComboBox.getItems().setAll(
                "Nije evidentirano",
                "Nije počela",
                "U toku",
                "Završena"
        );

        theoryStatusComboBox.setValue(
                TrainingPhaseStatus.display(
                        candidate.getTheoryStatus()
                )
        );

        drivingStatusComboBox.getItems().setAll(
                "Nije evidentirano",
                "Nije počela",
                "U toku",
                "Završena"
        );

        drivingStatusComboBox.setValue(
                TrainingPhaseStatus.display(
                        candidate.getDrivingStatus()
                )
        );

        documentsStatusComboBox.getItems().setAll(
                "Nije evidentirano",
                "Kompletna",
                "Nedostaju dokumenti"
        );

        documentsStatusComboBox.setValue(documentsStatus);

        trainingStatusComboBox.setValue(
                statusToDisplay(
                        candidate.getTrainingStatus()
                )
        );

        firstNameField.setEditable(false);

        lastNameField.setEditable(false);

        jmbgField.setEditable(false);

        contractNumberField.setEditable(false);

        phoneField.setEditable(false);

        emailField.setEditable(false);

        addressField.setEditable(false);

        priceField.setEditable(false);

        birthDatePicker.setDisable(true);

        instructorComboBox.setDisable(true);

        enrollmentDatePicker.setDisable(true);

        theoryStatusComboBox.setDisable(true);

        drivingStatusComboBox.setDisable(true);

        documentsStatusComboBox.setDisable(true);

        trainingStatusComboBox.setDisable(true);


        categoryComboBox.setEditable(false);

        categoryComboBox.setDisable(
                displayedCategories.isEmpty()
        );

        dialogSaveButton.setVisible(false);

        dialogSaveButton.setManaged(false);

        dialogCancelButton.setText("Zatvori");
    }
    private String statusToDisplay(TrainingStatus status) {

        if (status == null) {
            return "Nije evidentirano";
        }

        return switch (status) {

            case ACTIVE -> "Aktivan";

            case COMPLETED -> "Završen";

            case DROPPED -> "Odustao";
        };
    }
}
