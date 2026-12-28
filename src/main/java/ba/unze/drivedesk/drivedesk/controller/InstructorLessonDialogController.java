package ba.unze.drivedesk.drivedesk.controller;

import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.function.Consumer;

/** Demo lesson drawer; it previews a new row without writing to the database. */
public class InstructorLessonDialogController {
    @FXML private VBox dialogRoot;
    @FXML private DatePicker dateField;
    @FXML private TextField timeField;
    @FXML private ComboBox<String> candidateField;
    @FXML private ComboBox<String> categoryField;
    @FXML private ComboBox<String> typeField;
    @FXML private ComboBox<String> durationField;
    @FXML private TextField vehicleField;
    @FXML private Label validationLabel;

    private Runnable onClose = () -> {};
    private Consumer<LessonDraft> onSaved = draft -> {};

    public record LessonDraft(LocalDate date, String time, String candidate, String category,
                              String type, String duration, String vehicle) {}

    @FXML
    private void initialize() {
        prepareNewLesson();
    }

    public void setOnClose(Runnable onClose) {
        this.onClose = onClose == null ? () -> {} : onClose;
    }

    public void setOnSaved(Consumer<LessonDraft> onSaved) {
        this.onSaved = onSaved == null ? draft -> {} : onSaved;
    }

    public void prepareNewLesson() {
        dateField.setValue(LocalDate.now());
        timeField.setText("10:30");
        candidateField.setValue("Hana Omerović");
        categoryField.setValue("B");
        typeField.setValue("Vožnja");
        durationField.setValue("60 min");
        vehicleField.clear();
        validationLabel.setVisible(false);
        validationLabel.setManaged(false);
    }

    @FXML
    private void closeDialog() {
        onClose.run();
    }

    @FXML
    private void saveLesson() {
        String time = timeField.getText() == null ? "" : timeField.getText().trim();
        if (dateField.getValue() == null || time.isBlank() || candidateField.getValue() == null
                || categoryField.getValue() == null || typeField.getValue() == null
                || durationField.getValue() == null || !time.matches("(?:[01]\\d|2[0-3]):[0-5]\\d")) {
            validationLabel.setText("Unesite datum, vrijeme i sve obavezne podatke.");
            validationLabel.setVisible(true);
            validationLabel.setManaged(true);
            return;
        }

        LessonDraft draft = new LessonDraft(dateField.getValue(), time, candidateField.getValue(),
                categoryField.getValue(), typeField.getValue(), durationField.getValue(),
                vehicleField.getText() == null || vehicleField.getText().isBlank() ? "—" : vehicleField.getText().trim());
        PopupSuccessFeedback.show(dialogRoot, "Čas je dodan!",
                draft.candidate() + " · " + draft.date().format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                        + " u " + draft.time() + " (demo prikaz)",
                () -> {
                    onSaved.accept(draft);
                    onClose.run();
                });
    }
}
