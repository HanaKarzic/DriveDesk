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
import ba.unze.drivedesk.drivedesk.service.UserSession;
import ba.unze.drivedesk.drivedesk.service.NotificationService;
import ba.unze.drivedesk.drivedesk.service.ThemeManager;
import javafx.animation.Animation;
import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.scene.layout.Region;
import java.util.function.Consumer;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.scene.shape.SVGPath;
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
import javafx.scene.control.Alert;
import javafx.scene.paint.ImagePattern;
import javafx.scene.shape.Circle;
import java.util.prefs.Preferences;
import ba.unze.drivedesk.drivedesk.controller.SettingsController;
public class InstruktorDashboardController {

    private static final Locale BS_LOCALE = Locale.forLanguageTag("bs-BA");
    private static final Insets DEFAULT_CONTENT_PADDING = new Insets(24, 30, 40, 30);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter EXAM_DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy. HH:mm");

    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();
    private final CandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final LessonDAO lessonDAO = new MySQLLessonDAO();
    private final VehicleDAO vehicleDAO = new MySQLVehicleDAO();
    private final ExamService examService = new ExamService();
    private final DocumentService documentService = new DocumentService();
    @FXML private Region notificationDot;
    @FXML private Label notificationBadgeLabel;
    @FXML private StackPane notificationBellBtn;
    @FXML private Button themeToggleButton;
    private final Consumer<Boolean> themeListener = this::updateThemeButton;

    private void updateThemeButton(boolean dark) {
        themeToggleButton.setText(dark ? "☀" : "☾");
        themeToggleButton.setAccessibleText(dark ? "Svijetla tema" : "Tamna tema");
        themeToggleButton.setTooltip(new javafx.scene.control.Tooltip(dark ? "Svijetla tema" : "Tamna tema"));
    }

    @FXML private void toggleThemeFromHeader() {
        ThemeManager.toggleDarkMode();
    }


    private final NotificationService notificationService = new NotificationService();
    private final Timeline notificationRefreshTimer = new Timeline(new KeyFrame(Duration.seconds(30), e -> refreshNotificationBadge()));
    @FXML private Circle instructorProfileAvatar;
    private Map<Integer, Document> medicalDocsByCandidate = Map.of();
    private Map<Integer, Boolean> medicalChecklistByCandidate = Map.of();
    private Document activeMedicalDocument;

    @FXML private StackPane contentArea;
    @FXML private Parent homeContent;

    // Header & Stats
    @FXML private Label headerWelcomeLabel;
    @FXML private Label instructorProfileNameLabel;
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
    @FXML private ScrollPane todayLessonsScroll;
    @FXML private Label upcomingExamCandidatesSubtitle;
    @FXML private VBox upcomingExamCandidatesList;
    @FXML private VBox upcomingExamCandidatesEmptyBox;
    @FXML private ScrollPane upcomingExamCandidatesScroll;
    @FXML private Label remindersCountBadge;
    @FXML private VBox remindersContainer;
    @FXML private VBox remindersEmptyBox;
    @FXML private ScrollPane remindersScroll;
    @FXML private Label myVehicleName, myVehicleDetails, myVehicleMileage, myVehicleStatus, vehicleMileageFeedback;
    @FXML private TextField vehicleMileageInput;
    @FXML private Button vehicleMileageSaveButton;
    private Vehicle assignedVehicle;
    private Integer currentInstructorId;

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
    @FXML private HBox navStatistics;
    @FXML private HBox navSettings;

    @FXML
    private void initialize() {
        if (contentArea != null) {
            contentArea.setPadding(DEFAULT_CONTENT_PADDING);
        }
        if (medicalPreviewOverlay != null) {
            medicalPreviewOverlay.setVisible(false);
            medicalPreviewOverlay.setManaged(false);
        }
        loadInstructorProfileAvatar();
        refreshHomeDashboardData();
        configureDashboardHoverEffects();
        playDashboardEntrance();
        initializeNotificationBadge();
    }

    private void configureDashboardHoverEffects() {
        if (homeContent instanceof VBox content && !content.getChildren().isEmpty()
                && content.getChildren().get(0) instanceof HBox statCards) {
            for (Node card : statCards.getChildren()) {
                card.setOnMouseEntered(event -> animateDashboardCard(card, true));
                card.setOnMouseExited(event -> animateDashboardCard(card, false));
            }
        }
        for (HBox item : List.of(navHome, navCandidates, navSchedule, navLessons, navExams,
                navPayments, navReports, navDocuments, navStatistics, navSettings)) {
            if (item == null) continue;
            item.setOnMouseEntered(event -> animateDashboardScale(item, 1.025));
            item.setOnMouseExited(event -> animateDashboardScale(item, 1.0));
        }
    }

    private void playDashboardEntrance() {
        if (homeContent == null) return;
        homeContent.setOpacity(0);
        homeContent.setTranslateY(12);
        FadeTransition fade = new FadeTransition(Duration.millis(300), homeContent);
        fade.setFromValue(0); fade.setToValue(1); fade.setInterpolator(Interpolator.EASE_OUT);
        TranslateTransition rise = new TranslateTransition(Duration.millis(320), homeContent);
        rise.setFromY(12); rise.setToY(0); rise.setInterpolator(Interpolator.SPLINE(0.16, 1, 0.30, 1));
        new ParallelTransition(fade, rise).play();
        if (homeContent instanceof VBox content && !content.getChildren().isEmpty()
                && content.getChildren().get(0) instanceof HBox statCards) {
            int index = 0;
            for (Node card : statCards.getChildren()) {
                card.setOpacity(0);
                card.setTranslateY(8);
                FadeTransition cardFade = new FadeTransition(Duration.millis(240), card);
                cardFade.setFromValue(0); cardFade.setToValue(1); cardFade.setInterpolator(Interpolator.EASE_OUT);
                TranslateTransition cardRise = new TranslateTransition(Duration.millis(260), card);
                cardRise.setFromY(8); cardRise.setToY(0); cardRise.setInterpolator(Interpolator.EASE_OUT);
                ParallelTransition entry = new ParallelTransition(cardFade, cardRise);
                entry.setDelay(Duration.millis(80L + index++ * 55L));
                entry.play();
            }
        }
    }

    private void animateDashboardCard(Node card, boolean hovering) {
        ScaleTransition scale = new ScaleTransition(Duration.millis(170), card);
        scale.setToX(hovering ? 1.015 : 1.0);
        scale.setToY(hovering ? 1.015 : 1.0);
        scale.setInterpolator(Interpolator.SPLINE(0.16, 1, 0.30, 1));
        TranslateTransition lift = new TranslateTransition(Duration.millis(170), card);
        lift.setToY(hovering ? -3 : 0);
        lift.setInterpolator(Interpolator.SPLINE(0.16, 1, 0.30, 1));
        new ParallelTransition(scale, lift).play();
    }

    private void animateDashboardScale(Node node, double scaleValue) {
        ScaleTransition scale = new ScaleTransition(Duration.millis(130), node);
        scale.setToX(scaleValue);
        scale.setToY(scaleValue);
        scale.setInterpolator(Interpolator.EASE_OUT);
        scale.play();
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
            currentInstructorId = instructor.getInstructorId();
            refreshInstructorVehicle();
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

            List<Exam> upcomingExams = upcomingScheduledExams(myExams, today);

            updateStatCards(myCandidates.size(), todaysLessons.size(), completedLessons, upcomingExams.size());
            loadMedicalStatuses(currentUser, instructor.getInstructorId(), myCandidates, upcomingExams);
            renderTodayLessons(todaysLessons, candidateById);
            renderUpcomingExamCandidates(upcomingExams, candidateById);
            renderReminders(upcomingExams, candidateById);
        } catch (DAOException ignored) {
        }
    }

    static List<Exam> upcomingScheduledExams(List<Exam> exams, LocalDate today) {
        LocalDate referenceDate = today == null ? LocalDate.now() : today;
        if (exams == null || exams.isEmpty()) {
            return List.of();
        }
        return exams.stream()
                .filter(exam -> exam != null
                        && exam.getStatus() == ExamStatus.SCHEDULED
                        && exam.getExamDate() != null
                        && !exam.getExamDate().toLocalDate().isBefore(referenceDate))
                .sorted(Comparator.comparing(Exam::getExamDate))
                .toList();
    }

    private void refreshInstructorVehicle() {
        try {
            assignedVehicle = vehicleDAO.findByInstructorId(currentInstructorId).stream().findFirst().orElse(null);
        } catch (RuntimeException exception) {
            assignedVehicle = null;
            myVehicleName.setText("Podaci o vozilu nisu dostupni");
            myVehicleDetails.setText("Provjerite vezu s bazom podataka.");
            myVehicleMileage.setText("—");
            myVehicleStatus.setText("Nedostupno");
            vehicleMileageInput.setDisable(true);
            vehicleMileageSaveButton.setDisable(true);
            return;
        }
        if (assignedVehicle == null) {
            myVehicleName.setText("Vozilo nije dodijeljeno");
            myVehicleDetails.setText("Za dodjelu vozila obratite se administratoru.");
            myVehicleMileage.setText("—");
            myVehicleStatus.setText("Nedodijeljeno");
            vehicleMileageInput.clear();
            vehicleMileageInput.setDisable(true);
            vehicleMileageSaveButton.setDisable(true);
            return;
        }

        myVehicleName.setText(assignedVehicle.getDisplayName() + " (" + assignedVehicle.getYear() + ")");
        String registration = assignedVehicle.getRegistrationExpiry() == null
                ? "Registracija nije unesena"
                : "Registracija do " + assignedVehicle.getRegistrationExpiry().format(DateTimeFormatter.ofPattern("dd.MM.yyyy."));
        String service = assignedVehicle.isInService() ? "Na servisu"
                : assignedVehicle.isServiceDue() ? "Servis je dospio" : "Aktivno";
        String plate = safe(assignedVehicle.getPlate()).isBlank() ? "Tablice nisu unesene" : assignedVehicle.getPlate();
        myVehicleDetails.setText(plate + " • " + registration);
        myVehicleMileage.setText(java.text.NumberFormat.getIntegerInstance(BS_LOCALE)
                .format(assignedVehicle.getMileage()) + " km");
        myVehicleStatus.setText(service);
        vehicleMileageInput.setDisable(false);
        vehicleMileageSaveButton.setDisable(false);
        vehicleMileageFeedback.setText(assignedVehicle.isServiceDue() && !assignedVehicle.isInService()
                ? "Servis je dospio prema kilometraži." : "");
    }

    @FXML
    private void saveVehicleMileage() {
        if (assignedVehicle == null || currentInstructorId == null) return;
        try {
            String entered = vehicleMileageInput.getText() == null ? "" : vehicleMileageInput.getText().trim();
            int mileage = Integer.parseInt(entered);
            if (mileage <= assignedVehicle.getMileage()) {
                vehicleMileageFeedback.setText("Nova kilometraža mora biti veća od postojeće.");
                return;
            }
            if (mileage < 0) {
                vehicleMileageFeedback.setText("Unesite kilometražu veću ili jednaku nuli.");
                return;
            }
            boolean updated = vehicleDAO.updateMileageForInstructor(
                    assignedVehicle.getVehicleId(), currentInstructorId, mileage);
            if (!updated) {
                vehicleMileageFeedback.setText("Kilometraža nije sačuvana. Osvježite podatke i pokušajte ponovo.");
                return;
            }
            vehicleMileageInput.clear();
            vehicleMileageFeedback.setText("Kilometraža je sačuvana.");
            refreshInstructorVehicle();
        } catch (NumberFormatException exception) {
            vehicleMileageFeedback.setText("Unesite cijeli broj kilometara.");
        } catch (RuntimeException exception) {
            vehicleMileageFeedback.setText("Ažuriranje kilometraže nije uspjelo.");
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
            todayLessonsScroll.setVisible(false);
            todayLessonsScroll.setManaged(false);
            todayLessonsEmptyBox.setVisible(true);
            todayLessonsEmptyBox.setManaged(true);
            return;
        }
        todayLessonsScroll.setVisible(true);
        todayLessonsScroll.setManaged(true);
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
            String statusClass = switch (lesson.getLessonStatus() != null ? lesson.getLessonStatus() : LessonStatus.SCHEDULED) {
                case COMPLETED -> "schedule-status-completed";
                case CANCELLED -> "schedule-status-cancelled";
                default -> "schedule-status-scheduled";
            };

            Label timeLbl = new Label(timeText);
            timeLbl.getStyleClass().add("schedule-row-time");
            Label candLbl = new Label(candName);
            candLbl.getStyleClass().add("schedule-row-text");
            Label typeLbl = new Label(typeText);
            typeLbl.getStyleClass().add("schedule-row-text");
            Label statusLbl = new Label(statusText);
            statusLbl.getStyleClass().addAll("schedule-status", statusClass);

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
            upcomingExamCandidatesScroll.setVisible(false);
            upcomingExamCandidatesScroll.setManaged(false);
            upcomingExamCandidatesEmptyBox.setVisible(true);
            upcomingExamCandidatesEmptyBox.setManaged(true);
            if (upcomingExamCandidatesSubtitle != null) {
                upcomingExamCandidatesSubtitle.setText("Provjera ljekarskog uvjerenja prije ispita");
            }
            return;
        }

        upcomingExamCandidatesScroll.setVisible(true);
        upcomingExamCandidatesScroll.setManaged(true);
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

            StackPane avatar = new StackPane();
            avatar.getStyleClass().add("exam-candidate-avatar");
            Label initials = new Label(candidateInitials(candName));
            initials.getStyleClass().add("exam-candidate-avatar-text");
            avatar.getChildren().add(initials);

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

            row.getChildren().addAll(avatar, infoBox, medBadge);
            upcomingExamCandidatesList.getChildren().add(row);
        }
    }

    private void renderReminders(List<Exam> upcomingExams, Map<Integer, Candidate> candidateById) {
        if (remindersContainer == null || remindersEmptyBox == null || remindersCountBadge == null) {
            return;
        }
        remindersContainer.getChildren().clear();
        int count = 0;

        for (Exam exam : upcomingExams) {
            Candidate candidate = candidateById.get(exam.getCandidateId());
            String candName = !safe(exam.getCandidateName()).isEmpty()
                    ? exam.getCandidateName()
                    : candidate != null ? (safe(candidate.getFirstName()) + " " + safe(candidate.getLastName())).trim()
                    : "Kandidat #" + exam.getCandidateId();
            String dateStr = exam.getExamDate() != null ? exam.getExamDate().format(EXAM_DATE_FMT) : "Termin nije unesen";
            boolean delivered = hasMedicalDelivered(exam.getCandidateId());

            HBox item = new HBox(10);
            item.setAlignment(Pos.CENTER_LEFT);
            item.getStyleClass().add("reminder-row");
            item.getStyleClass().add(delivered ? "reminder-row-exam" : "reminder-row-warn");

            StackPane icon = new StackPane();
            icon.getStyleClass().addAll("reminder-icon", delivered ? "reminder-icon-calendar" : "reminder-icon-warning");
            SVGPath iconPath = new SVGPath();
            iconPath.setContent(delivered
                    ? "M4 3v3m12-3v3M3 8h14M4 5h12a1 1 0 011 1v10a1 1 0 01-1 1H4a1 1 0 01-1-1V6a1 1 0 011-1z"
                    : "M12 9v2m0 4h.01M10.29 3.86L1.82 18a2 2 0 001.71 3h16.94a2 2 0 001.71-3L13.71 3.86a2 2 0 00-3.42 0z");
            iconPath.getStyleClass().add("reminder-icon-svg");
            icon.getChildren().add(iconPath);

            String examType = exam.getExamType() != null ? exam.getExamType().getDisplayName() : "Ispit";
            Label title = new Label(delivered ? "Predstojeći ispit" : "Nedostaje ljekarsko uvjerenje");
            title.getStyleClass().add("reminder-title");
            Label candidateLine = new Label(candName + " · " + examType);
            candidateLine.getStyleClass().add("reminder-candidate");
            Label dateLine = new Label(dateStr);
            dateLine.getStyleClass().add("reminder-date");
            VBox details = new VBox(2, title, candidateLine, dateLine);
            details.setMinWidth(0);
            HBox.setHgrow(details, Priority.ALWAYS);
            item.getChildren().addAll(icon, details);
            item.setOnMouseClicked(e -> openMedicalPreviewForCandidate(exam.getCandidateId(), candName));
            remindersContainer.getChildren().add(item);
            count++;
        }

        remindersCountBadge.setText(String.valueOf(count));
        boolean empty = count == 0;
        remindersScroll.setVisible(!empty);
        remindersScroll.setManaged(!empty);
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

    @FXML private HBox navProfile;
    private ProfileController profileController;

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private String candidateInitials(String name) {
        String[] parts = safe(name).split("\\s+");
        if (parts.length == 0 || parts[0].isBlank()) return "?";
        String first = parts[0].substring(0, 1);
        return parts.length > 1 && !parts[parts.length - 1].isBlank()
                ? (first + parts[parts.length - 1].substring(0, 1)).toUpperCase(BS_LOCALE)
                : first.toUpperCase(BS_LOCALE);
    }


    // Označavanje trenutno aktivne stranice
    private void setActive(HBox selectedItem) {
        for (HBox item : List.of(
                navHome,
                navCandidates,
                navSchedule,
                navLessons,
                navExams,
                navPayments,
                navReports,
                navDocuments,
                navStatistics,
                navSettings,
                navProfile
        )) {
            item.getStyleClass().remove("active");
        }

        if (selectedItem != null) {
            selectedItem.getStyleClass().add("active");
        }
    }

    // =========================
    // NAVIGACIJA INSTRUKTORSKOG DASHBOARDA
    // =========================

    @FXML
    private void showHome() {
        if (contentArea == null || homeContent == null) {
            return;
        }

        contentArea.getChildren().setAll(homeContent);
            ThemeManager.install(contentArea.getScene());
        setActive(navHome);
        refreshHomeDashboardData();
        refreshNotificationBadge();
    }

    @FXML
    private void showCandidates() {
        setActive(navCandidates);
        loadInstructorPage(
                "/ba/unze/drivedesk/drivedesk/instruktor/pages/moji-kandidati.fxml"
        );
    }

    @FXML
    private void showSchedule() {
        setActive(navSchedule);
        loadInstructorPage(
                "/ba/unze/drivedesk/drivedesk/instruktor/pages/raspored-casova.fxml", controller -> {
                    if (controller instanceof InstructorScheduleController schedule) {
                        schedule.setOpenLessons(() -> {
                            setActive(navLessons);
                            loadInstructorPage("/ba/unze/drivedesk/drivedesk/instruktor/pages/evidencija-casova.fxml",
                                    lessonController -> {
                                        if (lessonController instanceof InstructorLessonsViewController lessons) {
                                            javafx.application.Platform.runLater(lessons::openLessonDialog);
                                        }
                                    });
                        });
                    }
                }
        );
    }

    @FXML
    private void showLessons() {
        setActive(navLessons);
        loadInstructorPage(
                "/ba/unze/drivedesk/drivedesk/instruktor/pages/evidencija-casova.fxml"
        );
    }

    @FXML
    private void scheduleFromHome() {
        setActive(navLessons);
        loadInstructorPage("/ba/unze/drivedesk/drivedesk/instruktor/pages/evidencija-casova.fxml", controller -> {
            if (controller instanceof InstructorLessonsViewController lessons) {
                javafx.application.Platform.runLater(lessons::openLessonDialog);
            }
        });
    }

    @FXML
    private void showExams() {
        setActive(navExams);
        loadInstructorPage(
                "/ba/unze/drivedesk/drivedesk/instruktor/pages/ispiti.fxml"
        );
    }

    @FXML
    private void showDocuments() {
        setActive(navDocuments);
        loadInstructorPage(
                "/ba/unze/drivedesk/drivedesk/instruktor/pages/dokumentacija.fxml"
        );
    }

    @FXML
    private void showSettings() {
        setActive(navSettings);
        loadInstructorPage(
                "/ba/unze/drivedesk/drivedesk/instruktor/pages/postavke.fxml"
        );
    }

    @FXML
    private void showProfile() {
        setActive(navProfile);
        loadInstructorPage(
                "/ba/unze/drivedesk/drivedesk/profil-instruktor.fxml"
        );
    }

    @FXML
    private void showPayments() {
        setActive(navPayments);
        loadInstructorPage("/ba/unze/drivedesk/drivedesk/uplate.fxml");
    }

    @FXML
    private void showReports() {
        setActive(navReports);
        loadInstructorPage("/ba/unze/drivedesk/drivedesk/izvjestaji.fxml");
    }

    @FXML
    private void showStatistics() {
        setActive(navStatistics);
        loadInstructorPage("/ba/unze/drivedesk/drivedesk/statistika.fxml");
    }

    /**
     * Učitava stranicu u centralni dio instruktorskog dashboarda.
     */
    private void initializeNotificationBadge() {
        updateThemeButton(ThemeManager.isDarkMode());
        themeToggleButton.sceneProperty().addListener((obs, previous, current) -> {
            ThemeManager.removeListener(themeListener);
            if (current != null) {
                ThemeManager.install(current);
                ThemeManager.addListener(themeListener);
                updateThemeButton(ThemeManager.isDarkMode());
            }
        });
        if (themeToggleButton.getScene() != null) {
            ThemeManager.install(themeToggleButton.getScene());
            ThemeManager.addListener(themeListener);
        }
        refreshNotificationBadge();
        notificationRefreshTimer.setCycleCount(Animation.INDEFINITE);
        notificationBellBtn.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) notificationRefreshTimer.stop();
            else { refreshNotificationBadge(); notificationRefreshTimer.play(); }
        });
        if (notificationBellBtn.getScene() != null) notificationRefreshTimer.play();
    }

    private void refreshNotificationBadge() {
        User currentUser = UserSession.getCurrentUser();
        if (currentUser == null || !currentUser.isActive()) {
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
    private void openNotificationsFromHeader() {
        NotificationPopover.show(notificationBellBtn, UserSession.getCurrentUser(), notificationService,
                () -> loadNotificationPage(true), () -> loadNotificationPage(false), this::updateNotificationBadge);
    }

    private void loadNotificationPage(boolean openComposer) {
        loadInstructorPage("/ba/unze/drivedesk/drivedesk/obavijesti.fxml", controller -> {
            if (controller instanceof NotificationsController notifications) {
                setActive(null);
                notifications.setOnUnreadCountChanged(this::updateNotificationBadge);
                if (openComposer) notifications.openComposeFromPopover();
            }
        });
    }

    private void loadInstructorPage(String resourcePath) {
        loadInstructorPage(resourcePath, controller -> {});
    }

    private void loadInstructorPage(String resourcePath, Consumer<Object> preparePage) {
        if (contentArea == null) {
            return;
        }

        try {
            var resource = getClass().getResource(resourcePath);

            if (resource == null) {
                throw new IOException(
                        "FXML datoteka nije pronađena: " + resourcePath
                );
            }

            FXMLLoader loader = new FXMLLoader(resource);

            if (resourcePath.endsWith("/postavke.fxml")) {
                loader.setController(new SettingsController());
            }

            Parent page = loader.load();
            if (!resourcePath.endsWith("/moji-kandidati.fxml")
                    && !resourcePath.endsWith("/evidencija-casova.fxml")) {
                DashboardController.decoratePageHeader(page);
            }
            preparePage.accept(loader.getController());
            contentArea.getChildren().setAll(page);
            ThemeManager.install(contentArea.getScene());

        } catch (IOException e) {
            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Greška pri otvaranju stranice");
            alert.setHeaderText("Stranica se ne može učitati");
            alert.setContentText(
                    "Došlo je do greške pri učitavanju stranice.\n"
                            + resourcePath + "\n\n"
                            + e.getMessage()
            );
            alert.showAndWait();
        }
    }

    /**
     * Privremeno sprečava povezivanje stranica koje još nisu
     * provjerene za instruktorski prikaz podataka.
     */
    private void showNotYetConnectedPage(String pageName, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(pageName);
        alert.setHeaderText(pageName);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    private void handleLogout() {
        try {
            var resource = getClass().getResource(
                    "/ba/unze/drivedesk/drivedesk/login.fxml"
            );

            if (resource == null) {
                throw new IOException("Login FXML datoteka nije pronađena.");
            }

            FXMLLoader loader = new FXMLLoader(resource);
            Parent loginRoot = loader.load();

            Stage stage = (Stage) contentArea.getScene().getWindow();

            notificationRefreshTimer.stop();
            UserSession.clear();

            stage.setScene(new Scene(loginRoot));
            stage.setTitle("DriveDesk - Prijava");
            stage.centerOnScreen();
            stage.show();

        } catch (IOException | NullPointerException e) {
            e.printStackTrace();

            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Greška pri odjavi");
            alert.setHeaderText("Odjava nije uspjela");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }
    private void loadInstructorProfileAvatar() {
        User currentUser = UserSession.getCurrentUser();

        if (currentUser == null || instructorProfileAvatar == null) {
            return;
        }

        try {
            Preferences preferences = Preferences.userRoot()
                    .node("DriveDesk/profileAppearance/" + currentUser.getUserId());

            String avatarPath = preferences.get("avatar", null);

            if (avatarPath == null || avatarPath.isBlank()) {
                return;
            }

            File avatarFile = new File(avatarPath);

            if (!avatarFile.exists() || !avatarFile.isFile()) {
                return;
            }

            Image avatarImage = new Image(
                    avatarFile.toURI().toString(),
                    64,
                    64,
                    true,
                    true
            );

            if (!avatarImage.isError()) {
                instructorProfileAvatar.setFill(new ImagePattern(avatarImage));
            }

        } catch (Exception e) {
            System.err.println("Greška pri učitavanju profilne slike: " + e.getMessage());
        }
    }
    }

