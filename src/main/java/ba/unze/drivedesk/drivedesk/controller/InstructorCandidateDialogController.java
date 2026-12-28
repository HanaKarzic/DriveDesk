package ba.unze.drivedesk.drivedesk.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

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

    private Runnable onClose = () -> {};

    @FXML
    private void initialize() {
        prepareNewCandidate();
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
}
