package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.LessonType;
import ba.unze.drivedesk.drivedesk.service.InstructorLessonService;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class InstructorLessonDialogController {
    @FXML private VBox dialogRoot;
    @FXML private DatePicker dateField;
    @FXML private TextField timeField;
    @FXML private ComboBox<CandidateOption> candidateField;
    @FXML private ComboBox<CategoryOption> categoryField;
    @FXML private ComboBox<String> typeField;
    @FXML private ComboBox<String> durationField;
    @FXML private ComboBox<String> statusField;
    @FXML private TextField vehicleField;
    @FXML private TextField notesField;
    @FXML private Label validationLabel;
    @FXML private Button saveButton;

    private final InstructorLessonService service = new InstructorLessonService();
    private Runnable onClose = () -> {};
    private Runnable onSaved = () -> {};

    private record CandidateOption(int id, String name) {
        @Override public String toString() { return name + " (ID: " + id + ")"; }
    }

    private record CategoryOption(int id, String code) {
        @Override public String toString() { return code; }
    }

    @FXML
    private void initialize() {
        statusField.getItems().setAll("Zakazan", "Održan");
        categoryField.setDisable(true);
        candidateField.valueProperty().addListener((obs, oldValue, selected) -> loadCategories(selected));
    }

    public void setOnClose(Runnable onClose) {
        this.onClose = onClose == null ? () -> {} : onClose;
    }

    public void setOnSaved(Runnable onSaved) {
        this.onSaved = onSaved == null ? () -> {} : onSaved;
    }

    public void prepareNewLesson() {
        dateField.setValue(LocalDate.now());
        timeField.clear();
        candidateField.setValue(null);
        candidateField.getItems().clear();
        categoryField.setValue(null);
        categoryField.getItems().clear();
        categoryField.setDisable(true);
        typeField.setValue("Vožnja");
        durationField.setValue("60 min");
        statusField.setValue("Zakazan");
        vehicleField.clear();
        notesField.clear();
        saveButton.setDisable(false);
        hideValidation();

        try {
            candidateField.getItems().setAll(service.activeCandidates().stream()
                    .map(c -> new CandidateOption(c.getCandidateId(), InstructorLessonService.fullName(c)))
                    .toList());
            if (candidateField.getItems().isEmpty()) {
                showValidation("Nemate aktivnih kandidata za evidentiranje časa.");
                saveButton.setDisable(true);
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
            showValidation("Učitavanje kandidata nije uspjelo. Provjerite prijavu i bazu.");
            saveButton.setDisable(true);
        }
    }

    private void loadCategories(CandidateOption selected) {
        categoryField.setValue(null);
        categoryField.getItems().clear();
        categoryField.setDisable(true);
        if (selected == null) return;
        hideValidation();

        try {
            categoryField.getItems().setAll(service.categoriesFor(selected.id()).stream()
                    .map(c -> new CategoryOption(c.categoryId(), c.categoryCode())).toList());
            categoryField.setDisable(categoryField.getItems().isEmpty());
            if (categoryField.getItems().size() == 1) {
                categoryField.getSelectionModel().selectFirst();
            } else if (categoryField.getItems().isEmpty()) {
                showValidation("Odabrani kandidat nema aktivnih kategorija.");
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
            showValidation("Učitavanje kategorija nije uspjelo.");
        }
    }

    @FXML
    private void closeDialog() {
        onClose.run();
    }

    @FXML
    private void saveLesson() {
        if (saveButton.isDisabled()) return;
        CandidateOption candidate = candidateField.getValue();
        CategoryOption category = categoryField.getValue();
        String time = timeField.getText() == null ? "" : timeField.getText().trim();

        if (dateField.getValue() == null || !time.matches("(?:[01]\\d|2[0-3]):[0-5]\\d")
                || candidate == null || category == null || typeField.getValue() == null
                || durationField.getValue() == null || statusField.getValue() == null) {
            showValidation("Unesite datum, vrijeme (HH:mm) i sve obavezne podatke.");
            return;
        }

        Lesson lesson = new Lesson();
        lesson.setCandidateId(candidate.id());
        lesson.setCategoryId(category.id());
        lesson.setLessonDate(LocalDateTime.of(dateField.getValue(), LocalTime.parse(time)));
        lesson.setLessonType("Vožnja".equals(typeField.getValue()) ? LessonType.PRACTICAL : LessonType.THEORY);
        lesson.setLessonStatus("Održan".equals(statusField.getValue()) ? LessonStatus.COMPLETED : LessonStatus.SCHEDULED);
        lesson.setDurationMinutes(Integer.parseInt(durationField.getValue().split(" ")[0]));
        lesson.setVehicle(optionalText(vehicleField));
        lesson.setNotes(optionalText(notesField));

        try {
            service.save(lesson);
        } catch (IllegalArgumentException | IllegalStateException e) {
            showValidation(e.getMessage());
            return;
        } catch (RuntimeException e) {
            e.printStackTrace();
            showValidation("Čas nije moguće sačuvati. Provjerite bazu i pokušajte ponovo.");
            return;
        }

        // Tek nakon uspjesnog INSERT-a osvjezavamo tabelu i prikazujemo potvrdu.
        saveButton.setDisable(true);
        onSaved.run();
        PopupSuccessFeedback.show(dialogRoot, "Čas je dodan!",
                candidate.name() + " · " + lesson.getLessonDate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")),
                onClose);
    }

    private static String optionalText(TextField field) {
        String value = field.getText();
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void hideValidation() {
        validationLabel.setVisible(false);
        validationLabel.setManaged(false);
    }

    private void showValidation(String message) {
        validationLabel.setText(message);
        validationLabel.setVisible(true);
        validationLabel.setManaged(true);
    }
}
