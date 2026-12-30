package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.dao.CandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.DAOException;
import ba.unze.drivedesk.drivedesk.dao.ExamDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.TrainingStatus;
import ba.unze.drivedesk.drivedesk.service.NotificationService;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class CandidateDialogController {

    private final CandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final NotificationService notificationService = new NotificationService();

    private Runnable onClose;
    private Consumer<Candidate> onSaved;
    private Candidate editingCandidate;
    private List<Instructor> availableInstructors = List.of();
    private List<ExamDAO.CategoryOption> availableCategories = List.of();

    @FXML private Label dialogTitleLabel;
    @FXML private Label dialogSubtitleLabel;
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField jmbgField;
    @FXML private DatePicker birthDatePicker;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private TextField addressField;
    @FXML private ComboBox<ExamDAO.CategoryOption> categoryComboBox;
    @FXML private ComboBox<Instructor> instructorComboBox;
    @FXML private DatePicker enrollmentDatePicker;
    @FXML private TextField priceField;
    @FXML private ComboBox<TrainingStatus> trainingStatusComboBox;
    @FXML private Label formErrorLabel;
    @FXML private Button dialogSaveButton;
    @FXML private Button dialogCancelButton;

    @FXML
    private void initialize() {
        if (categoryComboBox != null) {
            categoryComboBox.setConverter(new StringConverter<>() {
                @Override
                public String toString(ExamDAO.CategoryOption opt) {
                    return opt == null ? "" : opt.categoryCode() + " — " + opt.categoryName();
                }

                @Override
                public ExamDAO.CategoryOption fromString(String s) {
                    return null;
                }
            });
        }
        if (instructorComboBox != null) {
            instructorComboBox.setConverter(new StringConverter<>() {
                @Override
                public String toString(Instructor inst) {
                    return inst == null ? "" : (safe(inst.getFirstName()) + " " + safe(inst.getLastName())).trim();
                }

                @Override
                public Instructor fromString(String s) {
                    return null;
                }
            });
        }
        if (trainingStatusComboBox != null) {
            trainingStatusComboBox.setItems(FXCollections.observableArrayList(TrainingStatus.values()));
            trainingStatusComboBox.setConverter(new StringConverter<>() {
                @Override
                public String toString(TrainingStatus st) {
                    if (st == null) return "";
                    return switch (st) {
                        case ACTIVE -> "Aktivan u obuci";
                        case COMPLETED -> "Završio obuku";
                        case DROPPED -> "Odustao";
                    };
                }

                @Override
                public TrainingStatus fromString(String s) {
                    return null;
                }
            });
            trainingStatusComboBox.setValue(TrainingStatus.ACTIVE);
        }
        hideError();
    }

    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    public void setOnSaved(Consumer<Candidate> onSaved) {
        this.onSaved = onSaved;
    }

    public void configureOptions(List<Instructor> instructors,
                                 List<ExamDAO.CategoryOption> categories,
                                 Integer defaultInstructorId,
                                 boolean lockInstructor) {
        this.availableInstructors = instructors != null ? instructors : List.of();
        this.availableCategories = categories != null ? categories : List.of();

        if (categoryComboBox != null) {
            categoryComboBox.setItems(FXCollections.observableArrayList(this.availableCategories));
        }
        if (instructorComboBox != null) {
            instructorComboBox.setItems(FXCollections.observableArrayList(this.availableInstructors));
            if (defaultInstructorId != null) {
                this.availableInstructors.stream()
                        .filter(i -> i.getInstructorId() == defaultInstructorId)
                        .findFirst()
                        .ifPresent(instructorComboBox::setValue);
            }
            instructorComboBox.setDisable(lockInstructor && defaultInstructorId != null);
        }
    }

    public void prepareNewCandidate(Integer defaultInstructorId) {
        this.editingCandidate = null;
        hideError();
        if (dialogTitleLabel != null) dialogTitleLabel.setText("Novi kandidat");
        if (dialogSubtitleLabel != null) dialogSubtitleLabel.setText("Unesite podatke za upis novog kandidata u evidenciju");
        if (dialogSaveButton != null) {
            dialogSaveButton.setVisible(true);
            dialogSaveButton.setManaged(true);
            dialogSaveButton.setText("＋  Sačuvaj kandidata");
        }
        if (dialogCancelButton != null) dialogCancelButton.setText("Odustani");

        firstNameField.clear();
        lastNameField.clear();
        jmbgField.clear();
        birthDatePicker.setValue(null);
        phoneField.clear();
        emailField.clear();
        addressField.clear();
        priceField.setText("1450");
        enrollmentDatePicker.setValue(LocalDate.now());
        trainingStatusComboBox.setValue(TrainingStatus.ACTIVE);

        if (!availableCategories.isEmpty()) {
            availableCategories.stream()
                    .filter(c -> "B".equalsIgnoreCase(c.categoryCode()))
                    .findFirst()
                    .ifPresentOrElse(categoryComboBox::setValue, () -> categoryComboBox.setValue(availableCategories.get(0)));
        } else {
            categoryComboBox.setValue(null);
        }

        if (defaultInstructorId != null) {
            availableInstructors.stream()
                    .filter(i -> i.getInstructorId() == defaultInstructorId)
                    .findFirst()
                    .ifPresent(instructorComboBox::setValue);
        } else if (!availableInstructors.isEmpty()) {
            instructorComboBox.setValue(availableInstructors.get(0));
        }
    }

    public void prepareEditCandidate(Candidate candidate, List<ExamDAO.CategoryOption> existingCategories) {
        this.editingCandidate = candidate;
        hideError();
        if (dialogTitleLabel != null) dialogTitleLabel.setText("Uredi kandidata");
        if (dialogSubtitleLabel != null) dialogSubtitleLabel.setText("Ažurirajte kontakt podatke, kategoriju ili status obuke");
        if (dialogSaveButton != null) {
            dialogSaveButton.setVisible(true);
            dialogSaveButton.setManaged(true);
            dialogSaveButton.setText("Sačuvaj promjene");
        }
        if (dialogCancelButton != null) dialogCancelButton.setText("Odustani");

        firstNameField.setText(safe(candidate.getFirstName()));
        lastNameField.setText(safe(candidate.getLastName()));
        jmbgField.setText(safe(candidate.getJmbg()));
        birthDatePicker.setValue(candidate.getDateOfBirth());
        phoneField.setText(safe(candidate.getPhone()));
        emailField.setText(safe(candidate.getEmail()));
        addressField.setText(safe(candidate.getAddress()));
        priceField.setText(candidate.getTotalPrice() != null ? candidate.getTotalPrice().toPlainString() : "0");
        enrollmentDatePicker.setValue(candidate.getCreatedAt() != null ? candidate.getCreatedAt().toLocalDate() : LocalDate.now());
        trainingStatusComboBox.setValue(candidate.getTrainingStatus() != null ? candidate.getTrainingStatus() : TrainingStatus.ACTIVE);

        availableInstructors.stream()
                .filter(i -> i.getInstructorId() == candidate.getInstructorId())
                .findFirst()
                .ifPresent(instructorComboBox::setValue);

        if (existingCategories != null && !existingCategories.isEmpty()) {
            int firstCatId = existingCategories.get(0).categoryId();
            availableCategories.stream()
                    .filter(c -> c.categoryId() == firstCatId)
                    .findFirst()
                    .ifPresent(categoryComboBox::setValue);
        } else if (!availableCategories.isEmpty()) {
            categoryComboBox.setValue(availableCategories.get(0));
        }
    }

    @FXML
    private void saveCandidate(ActionEvent event) {
        hideError();

        String firstName = safe(firstNameField.getText());
        String lastName = safe(lastNameField.getText());
        String jmbg = safe(jmbgField.getText());
        String phone = safe(phoneField.getText());
        String email = safe(emailField.getText());
        String address = safe(addressField.getText());
        ExamDAO.CategoryOption category = categoryComboBox.getValue();
        Instructor instructor = instructorComboBox.getValue();
        TrainingStatus status = trainingStatusComboBox.getValue() != null ? trainingStatusComboBox.getValue() : TrainingStatus.ACTIVE;

        if (firstName.isEmpty() || lastName.isEmpty()) {
            showError("Ime i prezime kandidata su obavezni.");
            return;
        }
        if (!jmbg.matches("\\d{13}")) {
            showError("JMBG mora sadržavati tačno 13 cifara.");
            return;
        }
        if (instructor == null) {
            showError("Odaberite instruktora za kandidata.");
            return;
        }
        if (category == null) {
            showError("Odaberite kategoriju obuke.");
            return;
        }

        BigDecimal price;
        try {
            String rawPrice = safe(priceField.getText()).replace(",", ".");
            price = rawPrice.isEmpty() ? BigDecimal.ZERO : new BigDecimal(rawPrice);
            if (price.compareTo(BigDecimal.ZERO) < 0) {
                showError("Cijena obuke ne može biti negativna.");
                return;
            }
        } catch (NumberFormatException e) {
            showError("Unesite ispravan brojčani iznos cijene (npr. 1450).");
            return;
        }

        try {
            Optional<Candidate> duplicateJmbg = candidateDAO.findByJmbg(jmbg);
            if (duplicateJmbg.isPresent()) {
                if (editingCandidate == null || duplicateJmbg.get().getCandidateId() != editingCandidate.getCandidateId()) {
                    showError("Kandidat sa unesenim JMBG-om već postoji u bazi.");
                    return;
                }
            }

            boolean isNewCandidate = editingCandidate == null;
            Integer previousInstructorId = !isNewCandidate ? editingCandidate.getInstructorId() : null;

            Candidate target = editingCandidate != null ? editingCandidate : new Candidate();
            target.setFirstName(firstName);
            target.setLastName(lastName);
            target.setJmbg(jmbg);
            target.setDateOfBirth(birthDatePicker.getValue());
            target.setPhone(phone.isEmpty() ? null : phone);
            target.setEmail(email.isEmpty() ? null : email);
            target.setAddress(address.isEmpty() ? null : address);
            target.setInstructorId(instructor.getInstructorId());
            target.setTrainingStatus(status);
            target.setTotalPrice(price);

            if (isNewCandidate) {
                int newId = candidateDAO.insert(target);
                target.setCandidateId(newId);
            } else {
                candidateDAO.update(target);
            }

            candidateDAO.saveCandidateCategory(
                    target.getCandidateId(),
                    category.categoryId(),
                    enrollmentDatePicker.getValue() != null ? enrollmentDatePicker.getValue() : LocalDate.now(),
                    status
            );

            boolean instructorChanged = previousInstructorId == null
                    || previousInstructorId.intValue() != instructor.getInstructorId();
            if (isNewCandidate || instructorChanged) {
                try {
                    notificationService.notifyCandidateAssigned(
                            UserSession.getCurrentUser(),
                            target,
                            instructor,
                            category.categoryCode(),
                            !isNewCandidate
                    );
                } catch (Exception ignored) {
                }
            }

            if (onSaved != null) {
                onSaved.accept(target);
            }
            if (onClose != null) {
                onClose.run();
            }
        } catch (DAOException | IllegalArgumentException ex) {
            showError(ex.getMessage() != null ? ex.getMessage() : "Greška prilikom čuvanja kandidata.");
        }
    }

    private void showError(String message) {
        if (formErrorLabel != null) {
            formErrorLabel.setText(message);
            formErrorLabel.setVisible(true);
            formErrorLabel.setManaged(true);
        }
    }

    private void hideError() {
        if (formErrorLabel != null) {
            formErrorLabel.setVisible(false);
            formErrorLabel.setManaged(false);
        }
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    @FXML
    private void closeDialog(ActionEvent event) {
        if (onClose != null) {
            onClose.run();
        }
    }
}
