package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.HelloApplication;
import ba.unze.drivedesk.drivedesk.dao.CandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.DAOException;
import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.LessonDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLLessonDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLVehicleDAO;
import ba.unze.drivedesk.drivedesk.dao.VehicleDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentSummary;
import ba.unze.drivedesk.drivedesk.model.Document;
import ba.unze.drivedesk.drivedesk.model.Exam;
import ba.unze.drivedesk.drivedesk.model.ExamStatus;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.LessonType;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.model.Vehicle;
import ba.unze.drivedesk.drivedesk.service.DocumentService;
import ba.unze.drivedesk.drivedesk.service.ExamService;
import ba.unze.drivedesk.drivedesk.service.NotificationService;
import ba.unze.drivedesk.drivedesk.service.ThemeManager;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class InstruktorDashboardController {

    private static final Locale BS_LOCALE = Locale.forLanguageTag("bs-BA");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter EXAM_DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy. HH:mm");

    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();
    private final CandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final LessonDAO lessonDAO = new MySQLLessonDAO();
    private final ExamService examService = new ExamService();
    private final DocumentService documentService = new DocumentService();
    private final NotificationService notificationService = new NotificationService();
    private final VehicleDAO vehicleDAO = new MySQLVehicleDAO();

    private Map<Integer, Document> medicalDocsByCandidate = Map.of();
    private Map<Integer, Boolean> medicalChecklistByCandidate = Map.of();
    private Document activeMedicalDocument;

    @FXML private StackPane contentArea;
    @FXML private Parent homeContent;
    @FXML private HBox dashboardStatsRow;
    @FXML private HBox vehicleSummaryCard;
    @FXML private Label assignedVehicleLabel;
    @FXML private Label assignedVehicleMetaLabel;
    @FXML private Label assignedVehicleStatusLabel;
    @FXML private TextField mileageUpdateField;

    // Header & Stats
    @FXML private Label headerWelcomeLabel;
    @FXML private Label instructorProfileNameLabel;
    @FXML private Region notificationDot;
    @FXML private Label notificationBadgeLabel;
    @FXML private StackPane notificationBellBtn;
    @FXML private StackPane themeToggleBtn;
    @FXML private Label themeToggleIcon;
    @FXML private Label statCandidatesCount;
    @FXML private Label statCandidatesNote;
    @FXML private Label statTodayLessonsCount;
    @FXML private Label statTodayLessonsNote;
    @FXML private Label statCompletedLessonsCount;
    @FXML private Label statCompletedLessonsNote;
    @FXML private Label statUpcomingExamsCount;
    @FXML private Label statUpcomingExamsNote;

    // Home Panels
    @FXML private VBox todayLessonsList;
    @FXML private VBox todayLessonsEmptyBox;
    @FXML private Label upcomingExamCandidatesSubtitle;
    @FXML private VBox upcomingExamCandidatesList;
    @FXML private VBox upcomingExamCandidatesEmptyBox;
    @FXML private Label remindersCountBadge;
    @FXML private VBox remindersContainer;
    @FXML private VBox remindersEmptyBox;

    // Medical Preview Modal
    @FXML private StackPane medicalPreviewOverlay;
    @FXML private VBox medicalPreviewCard;
    @FXML private Label medPreviewCandidateLabel;
    @FXML private Label medPreviewSubtitleLabel;
    @FXML private Label medPreviewStatusBadge;
    @FXML private Label medPreviewSourceBadge;
    @FXML private Label medPreviewDocTitleLabel;
    @FXML private Label medPreviewFileMetaLabel;
    @FXML private Label medPreviewDescLabel;
    @FXML private ImageView medPreviewImageView;
    @FXML private TextArea medPreviewTextArea;
    @FXML private VBox medPreviewHintBox;
    @FXML private Label medPreviewHintTitleLabel;
    @FXML private Label medPreviewHintDescLabel;
    @FXML private Button medPreviewDownloadBtn;
    @FXML private Button medPreviewOpenBtn;

    // Stavke navigacije
    @FXML private HBox navHome;
    @FXML private HBox navCandidates;
    @FXML private HBox navSchedule;
    @FXML private HBox navLessons;
    @FXML private HBox navExams;
    @FXML private HBox navPayments;
    @FXML private HBox navReports;
    @FXML private HBox navDocuments;
    @FXML private HBox navSettings;

    @FXML
    private void initialize() {
        if (medicalPreviewOverlay != null) {
            medicalPreviewOverlay.setVisible(false);
            medicalPreviewOverlay.setManaged(false);
        }
        configureHomeCardHover();
        contentArea.sceneProperty().addListener((obs, oldScene, newScene) -> ThemeManager.install(newScene));
        ThemeManager.install(contentArea.getScene());
        updateThemeToggleIcon(ThemeManager.isDarkMode());
        ThemeManager.addListener(this::updateThemeToggleIcon);
        refreshHomeDashboardData();
        refreshNotificationBadge();
    }

    private void configureHomeCardHover() {
        if (dashboardStatsRow != null) {
            for (Node card : dashboardStatsRow.getChildren()) {
                card.setOnMouseEntered(event -> animateHomeCard(card, 1.035, -3));
                card.setOnMouseExited(event -> animateHomeCard(card, 1.0, 0));
            }
        }
        if (vehicleSummaryCard != null) {
            vehicleSummaryCard.setOnMouseEntered(event -> animateHomeCard(vehicleSummaryCard, 1.012, -2));
            vehicleSummaryCard.setOnMouseExited(event -> animateHomeCard(vehicleSummaryCard, 1, 0));
        }
    }

    private void animateHomeCard(Node card, double scale, double lift) {
        ScaleTransition grow = new ScaleTransition(Duration.millis(170), card);
        grow.setToX(scale);
        grow.setToY(scale);
        grow.setInterpolator(Interpolator.EASE_OUT);
        javafx.animation.TranslateTransition rise = new javafx.animation.TranslateTransition(Duration.millis(170), card);
        rise.setToY(lift);
        rise.setInterpolator(Interpolator.EASE_OUT);
        new ParallelTransition(grow, rise).play();
    }

    private void refreshHomeDashboardData() {
        User currentUser = UserSession.getCurrentUser();
        if (currentUser == null) {
            return;
        }
        try {
            Optional<Instructor> instructorOpt = instructorDAO.findByUserId(currentUser.getUserId());
            if (instructorOpt.isEmpty()) {
                return;
            }
            Instructor instructor = instructorOpt.get();
            refreshAssignedVehicle(instructor.getInstructorId());
            String fullName = (safe(instructor.getFirstName()) + " " + safe(instructor.getLastName())).trim();
            if (!fullName.isEmpty()) {
                if (headerWelcomeLabel != null) {
                    headerWelcomeLabel.setText("Dobrodošli, " + instructor.getFirstName());
                }
                if (instructorProfileNameLabel != null) {
                    instructorProfileNameLabel.setText(fullName);
                }
            }

            List<Candidate> myCandidates = candidateDAO.findAll().stream()
                    .filter(c -> c.getInstructorId() == instructor.getInstructorId())
                    .toList();
            Map<Integer, Candidate> candidateById = new HashMap<>();
            for (Candidate c : myCandidates) {
                candidateById.put(c.getCandidateId(), c);
            }

            List<Lesson> myLessons = lessonDAO.findByInstructorId(instructor.getInstructorId());
            List<Exam> myExams = examService.findByInstructorId(instructor.getInstructorId());

            LocalDate today = LocalDate.now();
            List<Lesson> todaysLessons = myLessons.stream()
                    .filter(l -> l.getLessonDate() != null && l.getLessonDate().toLocalDate().equals(today))
                    .sorted(Comparator.comparing(Lesson::getLessonDate))
                    .toList();

            long completedLessons = myLessons.stream()
                    .filter(l -> l.getLessonStatus() == LessonStatus.COMPLETED)
                    .count();

            LocalDateTime cutoff = LocalDateTime.now().minusHours(1);
            List<Exam> upcomingExams = myExams.stream()
                    .filter(e -> e.getStatus() == ExamStatus.SCHEDULED)
                    .filter(e -> e.getExamDate() == null || !e.getExamDate().isBefore(cutoff))
                    .sorted(Comparator.comparing(e -> e.getExamDate() != null ? e.getExamDate() : LocalDateTime.MAX))
                    .toList();
            if (upcomingExams.isEmpty()) {
                upcomingExams = myExams.stream()
                        .filter(e -> e.getStatus() == ExamStatus.SCHEDULED)
                        .sorted(Comparator.comparing(e -> e.getExamDate() != null ? e.getExamDate() : LocalDateTime.MAX))
                        .toList();
            }

            updateStatCards(myCandidates.size(), todaysLessons.size(), completedLessons, upcomingExams.size());
            loadMedicalStatuses(currentUser, instructor.getInstructorId(), myCandidates, upcomingExams);
            renderTodayLessons(todaysLessons, candidateById);
            renderUpcomingExamCandidates(upcomingExams, candidateById);
            renderReminders(upcomingExams);
        } catch (DAOException ignored) {
        }
    }

    private void refreshAssignedVehicle(int instructorId) {
        if (vehicleSummaryCard == null) return;
        try {
            List<Vehicle> assigned = vehicleDAO.findByInstructorId(instructorId);
            if (assigned.isEmpty()) {
                vehicleSummaryCard.setVisible(false);
                vehicleSummaryCard.setManaged(false);
                return;
            }
            Vehicle vehicle = assigned.get(0);
            vehicleSummaryCard.setVisible(true);
            vehicleSummaryCard.setManaged(true);
            assignedVehicleLabel.setText(vehicle.getDisplayName() + " · " + vehicle.getPlate());
            assignedVehicleMetaLabel.setText(String.format("%,d km · Godište %d · Registracija do %s", vehicle.getMileage(), vehicle.getYear(),
                    vehicle.getRegistrationExpiry() == null ? "nije unesena" : vehicle.getRegistrationExpiry().format(DateTimeFormatter.ofPattern("dd.MM.yyyy."))));
            boolean serviceDue = vehicle.isServiceDue();
            long registrationDays = vehicle.getRegistrationDaysLeft();
            String status = serviceDue ? "Potreban servis" : "Servis ispravan";
            if (registrationDays <= 30) status += registrationDays < 0 ? " · Registracija istekla" : " · Registracija za " + registrationDays + " d";
            assignedVehicleStatusLabel.setText(status);
            assignedVehicleStatusLabel.getStyleClass().removeAll("vehicle-status-ok", "vehicle-status-warning");
            assignedVehicleStatusLabel.getStyleClass().add(serviceDue || registrationDays <= 30 ? "vehicle-status-warning" : "vehicle-status-ok");
            mileageUpdateField.setText(String.valueOf(vehicle.getMileage()));
        } catch (DAOException ex) {
            assignedVehicleMetaLabel.setText("Podaci o vozilu trenutno nisu dostupni.");
        }
    }

    @FXML
    private void updateAssignedVehicleMileage() {
        User currentUser = UserSession.getCurrentUser();
        if (currentUser == null) return;
        try {
            Instructor instructor = instructorDAO.findByUserId(currentUser.getUserId()).orElse(null);
            if (instructor == null) return;
            List<Vehicle> assigned = vehicleDAO.findByInstructorId(instructor.getInstructorId());
            if (assigned.isEmpty()) return;
            int mileage = Integer.parseInt(mileageUpdateField.getText().trim());
            if (mileage < assigned.get(0).getMileage()) {
                assignedVehicleMetaLabel.setText("Nova kilometraža ne može biti manja od postojeće.");
                return;
            }
            vehicleDAO.updateMileage(assigned.get(0).getVehicleId(), mileage);
            refreshAssignedVehicle(instructor.getInstructorId());
        } catch (NumberFormatException ex) {
            assignedVehicleMetaLabel.setText("Unesite kilometražu kao cijeli broj.");
        } catch (DAOException ex) {
            assignedVehicleMetaLabel.setText("Ažuriranje kilometraže nije uspjelo.");
        }
    }

    private void updateStatCards(int candidatesCount, int todayCount, long completedCount, int upcomingExamsCount) {
        if (statCandidatesCount != null) {
            statCandidatesCount.setText(String.valueOf(candidatesCount));
        }
        if (statCandidatesNote != null) {
            statCandidatesNote.setText(candidatesCount == 0 ? "Nema dodijeljenih kandidata" : "Aktivno dodijeljeni Vama");
        }
        if (statTodayLessonsCount != null) {
            statTodayLessonsCount.setText(String.valueOf(todayCount));
        }
        if (statTodayLessonsNote != null) {
            statTodayLessonsNote.setText(todayCount == 0 ? "Nema zakazanih časova" : "Zakazano za današnji dan");
        }
        if (statCompletedLessonsCount != null) {
            statCompletedLessonsCount.setText(String.valueOf(completedCount));
        }
        if (statCompletedLessonsNote != null) {
            statCompletedLessonsNote.setText(completedCount == 0 ? "Nema realizovanih časova" : "Ukupno održanih časova");
        }
        if (statUpcomingExamsCount != null) {
            statUpcomingExamsCount.setText(String.valueOf(upcomingExamsCount));
        }
        if (statUpcomingExamsNote != null) {
            statUpcomingExamsNote.setText(upcomingExamsCount == 0 ? "Nema zakazanih ispita" : "Prijavljeni termini ispita");
        }
    }

    private void loadMedicalStatuses(User currentUser, int instructorId, List<Candidate> candidates, List<Exam> upcomingExams) {
        Set<Integer> ids = new LinkedHashSet<>();
        for (Candidate c : candidates) {
            ids.add(c.getCandidateId());
        }
        for (Exam exam : upcomingExams) {
            if (exam.getCandidateId() > 0) {
                ids.add(exam.getCandidateId());
            }
        }
        if (ids.isEmpty()) {
            medicalDocsByCandidate = Map.of();
            medicalChecklistByCandidate = Map.of();
            return;
        }
        try {
            medicalDocsByCandidate = documentService.findMedicalDocumentsForCandidates(new ArrayList<>(ids));
        } catch (Exception e) {
            medicalDocsByCandidate = Map.of();
        }

        Map<Integer, Boolean> checklist = new HashMap<>();
        try {
            List<CandidateDocumentSummary> summaries = documentService.findCandidateDocumentsForUser(currentUser, instructorId);
            for (CandidateDocumentSummary summary : summaries) {
                boolean submitted = summary.getItems().stream()
                        .anyMatch(it -> it.isSubmitted()
                                && it.getDocumentName() != null
                                && it.getDocumentName().toLowerCase(BS_LOCALE).contains("ljekarsko"));
                checklist.put(summary.getCandidateId(), submitted);
            }
        } catch (Exception ignored) {
        }
        medicalChecklistByCandidate = checklist;
    }

    private void renderTodayLessons(List<Lesson> lessons, Map<Integer, Candidate> candidateById) {
        if (todayLessonsList == null || todayLessonsEmptyBox == null) {
            return;
        }
        todayLessonsList.getChildren().clear();
        if (lessons.isEmpty()) {
            todayLessonsEmptyBox.setVisible(true);
            todayLessonsEmptyBox.setManaged(true);
            return;
        }
        todayLessonsEmptyBox.setVisible(false);
        todayLessonsEmptyBox.setManaged(false);

        for (Lesson lesson : lessons) {
            GridPane row = new GridPane();
            row.setHgap(10);
            row.getStyleClass().add("schedule-row");
            for (double pct : new double[]{16, 30, 27, 27}) {
                ColumnConstraints cc = new ColumnConstraints();
                cc.setPercentWidth(pct);
                row.getColumnConstraints().add(cc);
            }

            Candidate c = candidateById.get(lesson.getCandidateId());
            String candName = c != null ? (safe(c.getFirstName()) + " " + safe(c.getLastName())).trim() : ("Kandidat #" + lesson.getCandidateId());
            String timeText = lesson.getLessonDate() != null ? lesson.getLessonDate().format(TIME_FMT) : "—";
            String typeText = lesson.getLessonType() == LessonType.THEORY ? "Teorija" : "Praktična vožnja";
            String statusText = switch (lesson.getLessonStatus() != null ? lesson.getLessonStatus() : LessonStatus.SCHEDULED) {
                case COMPLETED -> "Održan";
                case CANCELLED -> "Otkazan";
                default -> "Zakazan";
            };

            Label timeLbl = new Label(timeText);
            timeLbl.getStyleClass().add("schedule-row-time");
            Label candLbl = new Label(candName);
            candLbl.getStyleClass().add("schedule-row-text");
            Label typeLbl = new Label(typeText);
            typeLbl.getStyleClass().add("schedule-row-text");
            Label statusLbl = new Label(statusText);
            statusLbl.getStyleClass().add("schedule-row-text");

            row.add(timeLbl, 0, 0);
            row.add(candLbl, 1, 0);
            row.add(typeLbl, 2, 0);
            row.add(statusLbl, 3, 0);
            todayLessonsList.getChildren().add(row);
        }
    }

    private void renderUpcomingExamCandidates(List<Exam> upcomingExams, Map<Integer, Candidate> candidateById) {
        if (upcomingExamCandidatesList == null || upcomingExamCandidatesEmptyBox == null) {
            return;
        }
        upcomingExamCandidatesList.getChildren().clear();
        if (upcomingExams.isEmpty()) {
            upcomingExamCandidatesEmptyBox.setVisible(true);
            upcomingExamCandidatesEmptyBox.setManaged(true);
            if (upcomingExamCandidatesSubtitle != null) {
                upcomingExamCandidatesSubtitle.setText("Provjera ljekarskog uvjerenja prije ispita");
            }
            return;
        }

        upcomingExamCandidatesEmptyBox.setVisible(false);
        upcomingExamCandidatesEmptyBox.setManaged(false);
        if (upcomingExamCandidatesSubtitle != null) {
            upcomingExamCandidatesSubtitle.setText("Kliknite na badge za pregled ljekarskog uvjerenja");
        }

        for (Exam exam : upcomingExams) {
            HBox row = new HBox(10);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("exam-candidate-row");

            Candidate cand = candidateById.get(exam.getCandidateId());
            String candName = !safe(exam.getCandidateName()).isEmpty()
                    ? exam.getCandidateName()
                    : (cand != null ? (safe(cand.getFirstName()) + " " + safe(cand.getLastName())).trim() : "Kandidat #" + exam.getCandidateId());

            String dateStr = exam.getExamDate() != null ? exam.getExamDate().format(EXAM_DATE_FMT) : "Termin na čekanju";
            String typeLabel = exam.getExamType() != null ? exam.getExamType().getBadgeLabel() : "Ispit";
            String catLabel = !safe(exam.getCategoryCode()).isEmpty() ? exam.getCategoryCode() : "B";

            Label nameLbl = new Label(candName);
            nameLbl.getStyleClass().add("exam-candidate-name");
            Label metaLbl = new Label(typeLabel + " (" + catLabel + ") • " + dateStr);
            metaLbl.getStyleClass().add("exam-candidate-meta");

            VBox infoBox = new VBox(2, nameLbl, metaLbl);
            HBox.setHgrow(infoBox, Priority.ALWAYS);

            Button medBadge = new Button();
            medBadge.getStyleClass().add("med-badge");
            boolean delivered = hasMedicalDelivered(exam.getCandidateId());
            if (delivered) {
                medBadge.setText("Ljekarsko: Dostavljeno");
                medBadge.getStyleClass().add("med-badge-ok");
            } else {
                medBadge.setText("Nedostaje ljekarsko");
                medBadge.getStyleClass().add("med-badge-missing");
            }
            medBadge.setOnMouseEntered(e -> playScalePulse(medBadge, 1.03));
            medBadge.setOnMouseExited(e -> playScalePulse(medBadge, 1.0));
            medBadge.setOnAction(e -> openMedicalPreviewForCandidate(exam.getCandidateId(), candName));

            row.getChildren().addAll(infoBox, medBadge);
            upcomingExamCandidatesList.getChildren().add(row);
        }
    }

    private void renderReminders(List<Exam> upcomingExams) {
        if (remindersContainer == null || remindersEmptyBox == null || remindersCountBadge == null) {
            return;
        }
        remindersContainer.getChildren().clear();
        int count = 0;

        for (Exam exam : upcomingExams) {
            String candName = !safe(exam.getCandidateName()).isEmpty() ? exam.getCandidateName() : "Kandidat";
            String dateStr = exam.getExamDate() != null ? exam.getExamDate().format(EXAM_DATE_FMT) : "uskoro";
            boolean delivered = hasMedicalDelivered(exam.getCandidateId());

            VBox item = new VBox(2);
            item.getStyleClass().add("reminder-row");
            if (!delivered) {
                item.getStyleClass().add("reminder-row-warn");
                Label title = new Label("Nedostaje ljekarsko: " + candName);
                title.getStyleClass().add("reminder-title");
                Label desc = new Label("Ispit zakazan za " + dateStr + " — provjerite dokumentaciju.");
                desc.getStyleClass().add("reminder-desc");
                desc.setWrapText(true);
                item.getChildren().addAll(title, desc);
            } else {
                Label title = new Label("Ispit: " + candName);
                title.getStyleClass().add("reminder-title");
                Label desc = new Label((exam.getExamType() != null ? exam.getExamType().getDisplayName() : "Ispit")
                        + " • " + dateStr + " (Ljekarsko dostavljeno)");
                desc.getStyleClass().add("reminder-desc");
                desc.setWrapText(true);
                item.getChildren().addAll(title, desc);
            }
            item.setOnMouseClicked(e -> openMedicalPreviewForCandidate(exam.getCandidateId(), candName));
            remindersContainer.getChildren().add(item);
            count++;
        }

        remindersCountBadge.setText(String.valueOf(count));
        boolean empty = count == 0;
        remindersEmptyBox.setVisible(empty);
        remindersEmptyBox.setManaged(empty);
    }

    private boolean hasMedicalDelivered(int candidateId) {
        return medicalDocsByCandidate.containsKey(candidateId)
                || Boolean.TRUE.equals(medicalChecklistByCandidate.get(candidateId));
    }

    private void openMedicalPreviewForCandidate(int candidateId, String candidateName) {
        if (medicalPreviewOverlay == null || medicalPreviewCard == null) {
            return;
        }
        Document doc = medicalDocsByCandidate.get(candidateId);
        if (doc == null) {
            try {
                doc = documentService.findCandidateMedicalDocument(candidateId).orElse(null);
            } catch (Exception ignored) {
            }
        }
        activeMedicalDocument = doc;

        medPreviewCandidateLabel.setText(!safe(candidateName).isEmpty() ? candidateName : "Kandidat");
        medPreviewSubtitleLabel.setText("Pregled ljekarskog uvjerenja prije ispita");
        medPreviewImageView.setVisible(false);
        medPreviewImageView.setManaged(false);
        medPreviewTextArea.setVisible(false);
        medPreviewTextArea.setManaged(false);
        medPreviewHintBox.setVisible(false);
        medPreviewHintBox.setManaged(false);

        medPreviewStatusBadge.getStyleClass().removeAll("med-badge-ok", "med-badge-missing");

        if (doc != null) {
            medPreviewStatusBadge.setText("Ljekarsko: Dostavljeno");
            medPreviewStatusBadge.getStyleClass().add("med-badge-ok");
            medPreviewSourceBadge.setText("EMAIL_IMAP".equalsIgnoreCase(doc.getSource()) ? "E-mail (IMAP)" : "Ručno pohranjeno");
            medPreviewDocTitleLabel.setText(!safe(doc.getTitle()).isEmpty() ? doc.getTitle() : "Ljekarsko uvjerenje");
            medPreviewFileMetaLabel.setText(safe(doc.getFileName()) + " • " + doc.getFormattedSize()
                    + (doc.getUploadedAt() != null ? " • " + doc.getUploadedAt().format(EXAM_DATE_FMT) : ""));
            medPreviewDescLabel.setText(!safe(doc.getDescription()).isEmpty()
                    ? doc.getDescription()
                    : "Dokument povezan sa profilom kandidata.");
            medPreviewDownloadBtn.setDisable(false);
            medPreviewOpenBtn.setDisable(false);

            String ext = doc.getFileExtension() == null ? "" : doc.getFileExtension().toLowerCase(Locale.ROOT);
            try {
                byte[] bytes = documentService.loadReadableBytes(UserSession.getCurrentUser(), doc);
                if (List.of("png", "jpg", "jpeg").contains(ext)) {
                    medPreviewImageView.setImage(new Image(new ByteArrayInputStream(bytes)));
                    medPreviewImageView.setVisible(true);
                    medPreviewImageView.setManaged(true);
                } else if ("txt".equals(ext)) {
                    medPreviewTextArea.setText(new String(bytes, StandardCharsets.UTF_8));
                    medPreviewTextArea.setVisible(true);
                    medPreviewTextArea.setManaged(true);
                } else {
                    medPreviewHintTitleLabel.setText("PDF / Dokument spreman za pregled");
                    medPreviewHintDescLabel.setText("Kliknite na 'Otvori u pregledniku' za prikaz ljekarskog uvjerenja.");
                    medPreviewHintBox.setVisible(true);
                    medPreviewHintBox.setManaged(true);
                }
            } catch (Exception ex) {
                medPreviewHintTitleLabel.setText("Ljekarsko uvjerenje evidentirano");
                medPreviewHintDescLabel.setText("Dokument možete otvoriti u vanjskom pregledniku ili preuzeti.");
                medPreviewHintBox.setVisible(true);
                medPreviewHintBox.setManaged(true);
            }
        } else if (Boolean.TRUE.equals(medicalChecklistByCandidate.get(candidateId))) {
            medPreviewStatusBadge.setText("Ljekarsko: Dostavljeno");
            medPreviewStatusBadge.getStyleClass().add("med-badge-ok");
            medPreviewSourceBadge.setText("Evidencija kandidata");
            medPreviewDocTitleLabel.setText("Ljekarsko uvjerenje potvrđeno u evidenciji");
            medPreviewFileMetaLabel.setText("Papirni dokument bez digitalnog priloga");
            medPreviewDescLabel.setText("Administrator je označio da je kandidat predao ljekarsko uvjerenje.");
            medPreviewDownloadBtn.setDisable(true);
            medPreviewOpenBtn.setDisable(true);
            medPreviewHintTitleLabel.setText("Potvrđeno u evidenciji");
            medPreviewHintDescLabel.setText("Nema priložene digitalne datoteke za pregled.");
            medPreviewHintBox.setVisible(true);
            medPreviewHintBox.setManaged(true);
        } else {
            medPreviewStatusBadge.setText("Nedostaje ljekarsko");
            medPreviewStatusBadge.getStyleClass().add("med-badge-missing");
            medPreviewSourceBadge.setText("Potrebna dostava");
            medPreviewDocTitleLabel.setText("Ljekarsko uvjerenje još nije dostavljeno");
            medPreviewFileMetaLabel.setText("Nema pronađenog dokumenta u bazi niti e-mail prilozima");
            medPreviewDescLabel.setText("Kandidat može poslati skenirano uvjerenje putem e-maila ili ga administrator može učitati u Dokumentaciju.");
            medPreviewDownloadBtn.setDisable(true);
            medPreviewOpenBtn.setDisable(true);
            medPreviewHintTitleLabel.setText("Nedostaje ljekarsko uvjerenje");
            medPreviewHintDescLabel.setText("Provjerite dostavu dokumenta prije početka ispita.");
            medPreviewHintBox.setVisible(true);
            medPreviewHintBox.setManaged(true);
        }

        medicalPreviewOverlay.setOpacity(0);
        medicalPreviewOverlay.setManaged(true);
        medicalPreviewOverlay.setVisible(true);
        medicalPreviewCard.setScaleX(0.95);
        medicalPreviewCard.setScaleY(0.95);

        FadeTransition fade = new FadeTransition(Duration.millis(180), medicalPreviewOverlay);
        fade.setFromValue(0);
        fade.setToValue(1);
        ScaleTransition scale = new ScaleTransition(Duration.millis(200), medicalPreviewCard);
        scale.setToX(1.0);
        scale.setToY(1.0);
        new ParallelTransition(fade, scale).play();
    }

    @FXML
    private void closeMedicalPreview() {
        if (medicalPreviewOverlay == null || !medicalPreviewOverlay.isVisible()) {
            return;
        }
        FadeTransition fade = new FadeTransition(Duration.millis(140), medicalPreviewOverlay);
        fade.setToValue(0);
        ScaleTransition scale = new ScaleTransition(Duration.millis(140), medicalPreviewCard);
        scale.setToX(0.96);
        scale.setToY(0.96);
        ParallelTransition out = new ParallelTransition(fade, scale);
        out.setOnFinished(e -> {
            medicalPreviewOverlay.setVisible(false);
            medicalPreviewOverlay.setManaged(false);
        });
        out.play();
    }

    @FXML
    private void openMedicalPreviewExternal() {
        if (activeMedicalDocument == null) {
            return;
        }
        try {
            Path temp = documentService.prepareTempFileForOpen(UserSession.getCurrentUser(), activeMedicalDocument);
            HelloApplication.openExternalFile(temp);
        } catch (Exception ignored) {
        }
    }

    @FXML
    private void downloadMedicalPreview() {
        if (activeMedicalDocument == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Preuzmi ljekarsko uvjerenje");
        chooser.setInitialFileName(activeMedicalDocument.getFileName());
        Window owner = contentArea != null && contentArea.getScene() != null ? contentArea.getScene().getWindow() : null;
        File target = chooser.showSaveDialog(owner);
        if (target != null) {
            try {
                documentService.exportToDestination(UserSession.getCurrentUser(), activeMedicalDocument, target.toPath());
            } catch (Exception ignored) {
            }
        }
    }

    private void playScalePulse(Node node, double scale) {
        ScaleTransition st = new ScaleTransition(Duration.millis(130), node);
        st.setToX(scale);
        st.setToY(scale);
        st.play();
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    // Označavanje trenutno aktivne stranice
    private void setActive(HBox selectedItem) {
        navHome.getStyleClass().remove("active");
        navCandidates.getStyleClass().remove("active");
        navSchedule.getStyleClass().remove("active");
        navLessons.getStyleClass().remove("active");
        navExams.getStyleClass().remove("active");
        navPayments.getStyleClass().remove("active");
        if (navReports != null) navReports.getStyleClass().remove("active");
        navDocuments.getStyleClass().remove("active");
        navSettings.getStyleClass().remove("active");

        if (selectedItem != null && !selectedItem.getStyleClass().contains("active")) {
            selectedItem.getStyleClass().add("active");
        }
    }

    private void refreshNotificationBadge() {
        User currentUser = UserSession.getCurrentUser();
        if (currentUser == null) {
            updateNotificationBadge(0);
            return;
        }
        try {
            updateNotificationBadge(notificationService.getUnreadCount(currentUser.getUserId()));
        } catch (Exception ignored) {
            updateNotificationBadge(0);
        }
    }

    private void updateNotificationBadge(int count) {
        if (notificationDot != null) {
            notificationDot.setVisible(false);
            notificationDot.setManaged(false);
        }
        if (notificationBadgeLabel != null) {
            boolean show = count > 0;
            notificationBadgeLabel.setText(count > 99 ? "99+" : String.valueOf(count));
            notificationBadgeLabel.setVisible(show);
            notificationBadgeLabel.setManaged(show);
        }
    }

    @FXML
    private void toggleThemeFromHeader() {
        ThemeManager.toggleDarkMode();
    }

    private void updateThemeToggleIcon(boolean dark) {
        if (themeToggleIcon != null) {
            themeToggleIcon.setText(dark ? "☀" : "🌙");
        }
        if (themeToggleBtn != null) {
            javafx.scene.control.Tooltip.install(themeToggleBtn,
                    new javafx.scene.control.Tooltip(dark ? "Prebaci na svijetli način" : "Prebaci na tamni način"));
        }
    }

    @FXML
    private void openNotificationsFromHeader() {
        NotificationPopover.show(notificationBellBtn, UserSession.getCurrentUser(), notificationService,
                () -> loadPage("/ba/unze/drivedesk/drivedesk/obavijesti.fxml", true),
                () -> loadPage("/ba/unze/drivedesk/drivedesk/obavijesti.fxml", false),
                this::updateNotificationBadge);
    }

    @FXML
    private void showHome() {
        setActive(navHome);
        contentArea.getChildren().setAll(homeContent);
        refreshHomeDashboardData();
        refreshNotificationBadge();
    }

    @FXML
    private void showCandidates() {
        setActive(navCandidates);
        loadPage("moji-kandidati.fxml");
    }

    @FXML
    private void showSchedule() {
        setActive(navSchedule);
        loadPage("raspored-casova.fxml");
    }

    @FXML
    private void showLessons() {
        setActive(navLessons);
        loadPage("evidencija-casova.fxml");
    }

    @FXML
    private void showExams() {
        setActive(navExams);
        loadPage("ispiti.fxml");
    }

    @FXML
    private void showPayments() {
        setActive(navPayments);
        loadPage("/ba/unze/drivedesk/drivedesk/uplate.fxml");
    }

    @FXML
    private void showReports() {
        setActive(navReports);
        loadPage("/ba/unze/drivedesk/drivedesk/izvjestaji.fxml");
    }

    @FXML
    private void showNotifications() {
        setActive(null);
        loadPage("/ba/unze/drivedesk/drivedesk/obavijesti.fxml");
    }

    @FXML
    private void showDocuments() {
        setActive(navDocuments);
        loadPage("dokumentacija.fxml");
    }

    @FXML
    private void showSettings() {
        setActive(navSettings);
        loadPage("postavke.fxml");
    }

    // Učitavanje odabrane stranice
    private void loadPage(String fileName) {
        loadPage(fileName, false);
    }

    private void loadPage(String fileName, boolean openNotificationComposer) {
        try {
            String path = fileName.startsWith("/")
                    ? fileName
                    : "/ba/unze/drivedesk/drivedesk/instruktor/pages/" + fileName;

            FXMLLoader loader = new FXMLLoader(getClass().getResource(path));
            Parent page = loader.load();
            DashboardController.decoratePageHeader(page);

            if (path.endsWith("/obavijesti.fxml") && loader.getController() instanceof NotificationsController nc) {
                nc.setOnUnreadCountChanged(this::updateNotificationBadge);
                if (openNotificationComposer) nc.openComposeFromPopover();
            }
            if ((path.endsWith("/obavijesti.fxml") || path.endsWith("/izvjestaji.fxml")) && page instanceof Region region) {
                region.setPadding(new Insets(18, 28, 18, 28));
                region.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
            }

            contentArea.getChildren().setAll(page);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleLogout() {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/ba/unze/drivedesk/drivedesk/login.fxml")
            );

            Parent loginRoot = loader.load();
            Stage stage = (Stage) contentArea.getScene().getWindow();
            UserSession.clear();

            stage.setTitle("DriveDesk - Prijava");
            stage.setScene(new Scene(loginRoot));
            stage.show();
        } catch (IOException | RuntimeException e) {
            e.printStackTrace();
        }
    }
}

