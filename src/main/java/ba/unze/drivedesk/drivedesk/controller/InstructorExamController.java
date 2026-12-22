package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.HelloApplication;
import ba.unze.drivedesk.drivedesk.dao.CandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.DAOException;
import ba.unze.drivedesk.drivedesk.dao.ExamDAO;
import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.LessonDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLLessonDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentItem;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentSummary;
import ba.unze.drivedesk.drivedesk.model.Document;
import ba.unze.drivedesk.drivedesk.model.Exam;
import ba.unze.drivedesk.drivedesk.model.ExamStatus;
import ba.unze.drivedesk.drivedesk.model.ExamType;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.LessonType;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.service.DocumentService;
import ba.unze.drivedesk.drivedesk.service.ExamService;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import ba.unze.drivedesk.drivedesk.validation.ExamValidator;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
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

public class InstructorExamController {

    private static final int PAGE_SIZE = 8;
    private static final Locale BS_LOCALE = Locale.forLanguageTag("bs-BA");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy. • HH:mm");

    private final ExamService examService = new ExamService();
    private final DocumentService documentService = new DocumentService();
    private final CandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();
    private final LessonDAO lessonDAO = new MySQLLessonDAO();

    private final ObservableList<Exam> tableItems = FXCollections.observableArrayList();
    private List<Exam> instructorExams = List.of();
    private List<Exam> filteredExams = List.of();
    private List<Candidate> myCandidates = List.of();
    private List<Lesson> myLessons = List.of();
    private List<ExamDAO.CategoryOption> allCategories = List.of();
    private Map<Integer, List<ExamDAO.CategoryOption>> candidateCategories = Map.of();
    private final Map<Integer, Candidate> candidateMap = new HashMap<>();
    private Map<Integer, Document> medicalDocsByCandidate = Map.of();
    private Map<Integer, Boolean> medicalChecklistByCandidate = Map.of();

    private Instructor currentInstructor;
    private int currentPage = 1;
    private Exam editingExam;
    private Exam activeDetailsExam;
    private Exam upcomingExam;
    private Document activeMedicalDocument;

    // Header & KPI
    @FXML private VBox pageContent;
    @FXML private Node heroBannerCard;
    @FXML private HBox kpiRow;
    @FXML private StackPane kpiTotalCard;
    @FXML private StackPane kpiUpcomingCard;
    @FXML private StackPane kpiPassedCard;
    @FXML private StackPane kpiFailedCard;
    @FXML private HBox upcomingSpotlightCard;
    @FXML private Label instructorScopeSubtitle;
    @FXML private Button addExamButton;
    @FXML private Label totalExamsLabel;
    @FXML private Label upcomingExamsLabel;
    @FXML private Label passedExamsLabel;
    @FXML private Label failedExamsLabel;

    // Upcoming spotlight
    @FXML private Label upcomingTitleLabel;
    @FXML private Label upcomingDescriptionLabel;
    @FXML private Label upcomingDateLabel;
    @FXML private Label upcomingLocationPill;
    @FXML private Button upcomingMedicalBadge;

    // Table & Filters
    @FXML private Label recordedCountBadge;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private ComboBox<String> typeFilter;
    @FXML private ComboBox<String> resultFilter;
    @FXML private Button clearFiltersButton;
    @FXML private TableView<Exam> examsTable;
    @FXML private TableColumn<Exam, String> candidateColumn;
    @FXML private TableColumn<Exam, String> categoryColumn;
    @FXML private TableColumn<Exam, ExamType> typeColumn;
    @FXML private TableColumn<Exam, String> dateColumn;
    @FXML private TableColumn<Exam, String> timeColumn;
    @FXML private TableColumn<Exam, String> locationColumn;
    @FXML private TableColumn<Exam, Void> medicalColumn;
    @FXML private TableColumn<Exam, ExamStatus> statusColumn;
    @FXML private TableColumn<Exam, Void> actionsColumn;

    // Pagination
    @FXML private Label paginationInfoLabel;
    @FXML private Button prevPageButton;
    @FXML private HBox pageNumbersBox;
    @FXML private Button nextPageButton;

    // Overlay Drawer (Form + Details)
    @FXML private StackPane examOverlay;
    @FXML private Region overlayBackdrop;
    @FXML private VBox examDrawerCard;

    // Form View
    @FXML private VBox formView;
    @FXML private Label drawerTitleLabel;
    @FXML private Label drawerSubtitleLabel;
    @FXML private ComboBox<Candidate> candidateCombo;
    @FXML private ComboBox<ExamDAO.CategoryOption> categoryCombo;
    @FXML private ComboBox<ExamType> examTypeCombo;
    @FXML private DatePicker examDatePicker;
    @FXML private TextField examTimeField;
    @FXML private TextField locationField;
    @FXML private ComboBox<ExamStatus> statusCombo;
    @FXML private TextField attemptField;
    @FXML private TextField scoreField;
    @FXML private TextArea notesArea;
    @FXML private Label formErrorLabel;
    @FXML private Button saveExamButton;

    // Details View
    @FXML private VBox detailsView;
    @FXML private Label detailCandidateLabel;
    @FXML private Label detailMetaLabel;
    @FXML private Label detailStatusBadge;
    @FXML private Label detailCategoryLabel;
    @FXML private Button detailMedicalBadge;
    @FXML private Label detailTypeLabel;
    @FXML private Label detailDateLabel;
    @FXML private Label detailLocationLabel;
    @FXML private Label detailAttemptLabel;
    @FXML private Label detailScoreLabel;
    @FXML private ProgressBar detailScoreBar;
    @FXML private Label detailReadinessLabel;
    @FXML private Label detailNotesLabel;
    @FXML private Button detailEditButton;

    // Medical Preview View
    @FXML private VBox medicalPreviewView;
    @FXML private Label medPreviewCandidateLabel;
    @FXML private Label medPreviewSubtitleLabel;
    @FXML private Label medPreviewStatusBadge;
    @FXML private Label medPreviewSourceBadge;
    @FXML private Label medPreviewDocTitleLabel;
    @FXML private Label medPreviewFileMetaLabel;
    @FXML private Label medPreviewDescLabel;
    @FXML private ImageView medPreviewImageView;
    @FXML private TextArea medPreviewTextArea;
    @FXML private VBox medPreviewExternalHintBox;
    @FXML private Label medPreviewHintTitleLabel;
    @FXML private Label medPreviewHintDescLabel;
    @FXML private Button medPreviewDownloadBtn;
    @FXML private Button medPreviewOpenBtn;

    @FXML
    private void initialize() {
        if (examOverlay != null) {
            examOverlay.setVisible(false);
            examOverlay.setManaged(false);
        }
        configureFilters();
        configureTable();
        configureForm();
        configureHoverEffects();
        loadData();
        playEntrance();
    }

    private void configureFilters() {
        categoryFilter.setItems(FXCollections.observableArrayList("Sve kategorije"));
        categoryFilter.setValue("Sve kategorije");

        typeFilter.setItems(FXCollections.observableArrayList(
                "Sve vrste",
                ExamType.THEORY.getDisplayName(),
                ExamType.FIRST_AID.getDisplayName(),
                ExamType.PRACTICAL.getDisplayName()
        ));
        typeFilter.setValue("Sve vrste");

        resultFilter.setItems(FXCollections.observableArrayList(
                "Svi rezultati",
                ExamStatus.SCHEDULED.getLabel(),
                ExamStatus.PASSED.getLabel(),
                ExamStatus.FAILED.getLabel(),
                ExamStatus.POSTPONED.getLabel()
        ));
        resultFilter.setValue("Svi rezultati");

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            currentPage = 1;
            applyFilters();
        });
        categoryFilter.valueProperty().addListener((obs, oldVal, newVal) -> {
            currentPage = 1;
            applyFilters();
        });
        typeFilter.valueProperty().addListener((obs, oldVal, newVal) -> {
            currentPage = 1;
            applyFilters();
        });
        resultFilter.valueProperty().addListener((obs, oldVal, newVal) -> {
            currentPage = 1;
            applyFilters();
        });
    }

    private void configureTable() {
        examsTable.setItems(tableItems);
        examsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        examsTable.setFixedCellSize(56);
        examsTable.setRowFactory(tv -> {
            javafx.scene.control.TableRow<Exam> row = new javafx.scene.control.TableRow<>();
            row.setOnMouseEntered(e -> {
                if (!row.isEmpty()) playScalePulse(row, 1.003);
            });
            row.setOnMouseExited(e -> {
                if (!row.isEmpty()) playScalePulse(row, 1.0);
            });
            row.itemProperty().addListener((obs, prev, next) -> {
                if (next != null && prev != next) {
                    row.setOpacity(0);
                    row.setTranslateY(6);
                    FadeTransition fade = new FadeTransition(Duration.millis(200), row);
                    fade.setFromValue(0);
                    fade.setToValue(1);
                    TranslateTransition move = new TranslateTransition(Duration.millis(200), row);
                    move.setFromY(6);
                    move.setToY(0);
                    ParallelTransition pt = new ParallelTransition(fade, move);
                    pt.setDelay(Duration.millis(Math.min(Math.max(0, row.getIndex()), 8) * 22L));
                    pt.play();
                }
            });
            return row;
        });

        candidateColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                safeText(cell.getValue().getCandidateName(), "Nepoznat kandidat")
        ));
        candidateColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Exam exam = getTableRow() == null ? null : getTableRow().getItem();
                Label nameLabel = new Label(item);
                nameLabel.getStyleClass().add("cell-primary");
                String jmbg = exam != null && exam.getCandidateJmbg() != null ? exam.getCandidateJmbg() : "";
                if (!jmbg.isBlank()) {
                    Label sub = new Label("JMBG: " + jmbg);
                    sub.getStyleClass().add("cell-muted");
                    VBox box = new VBox(1, nameLabel, sub);
                    setGraphic(box);
                } else {
                    setGraphic(nameLabel);
                }
                setText(null);
            }
        });

        categoryColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                safeText(cell.getValue().getCategoryCode(), "B")
        ));
        categoryColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(item);
                badge.getStyleClass().add("category-chip");
                setGraphic(badge);
            }
        });

        typeColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getExamType()));
        typeColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(ExamType item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Label pill = new Label(item.getBadgeLabel());
                pill.getStyleClass().addAll("exam-pill", switch (item) {
                    case THEORY -> "pill-theory";
                    case FIRST_AID -> "pill-first-aid";
                    case PRACTICAL -> "pill-practical";
                });
                setGraphic(pill);
            }
        });

        dateColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getExamDate() != null ? cell.getValue().getExamDate().format(DATE_FORMAT) : "—"
        ));

        timeColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getExamDate() != null ? cell.getValue().getExamDate().format(TIME_FORMAT) : "—"
        ));

        locationColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                extractLocation(cell.getValue())
        ));

        if (medicalColumn != null) {
            medicalColumn.setCellFactory(col -> new TableCell<>() {
                private final Button medBtn = new Button();

                {
                    medBtn.getStyleClass().add("med-badge");
                    medBtn.setOnMouseEntered(e -> playScalePulse(medBtn, 1.03));
                    medBtn.setOnMouseExited(e -> playScalePulse(medBtn, 1.0));
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    Exam exam = getTableRow() == null ? null : getTableRow().getItem();
                    if (empty || exam == null) {
                        setGraphic(null);
                        return;
                    }
                    styleMedicalBadge(medBtn, exam.getCandidateId(), safeText(exam.getCandidateName(), "Kandidat"));
                    setGraphic(medBtn);
                }
            });
        }

        statusColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getStatus()));
        statusColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(ExamStatus item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Exam exam = getTableRow() == null ? null : getTableRow().getItem();
                String scoreSuffix = (exam != null && exam.getScore() != null)
                        ? " (" + exam.getScore().stripTrailingZeros().toPlainString() + "%)"
                        : "";
                Label badge = new Label(item.getLabel() + scoreSuffix);
                badge.getStyleClass().addAll("exam-pill", switch (item) {
                    case SCHEDULED -> "pill-scheduled";
                    case PASSED -> "pill-passed";
                    case FAILED -> "pill-failed";
                    case POSTPONED -> "pill-postponed";
                });
                setGraphic(badge);
            }
        });

        actionsColumn.setCellFactory(col -> new TableCell<>() {
            private final Button detailsBtn = new Button("Detalji");
            private final Button editBtn = new Button("Uredi");
            private final HBox box = new HBox(6, detailsBtn, editBtn);

            {
                box.setAlignment(Pos.CENTER);
                detailsBtn.getStyleClass().addAll("table-action-btn", "action-details");
                editBtn.getStyleClass().addAll("table-action-btn", "action-edit");
                detailsBtn.setOnAction(e -> {
                    Exam item = getTableRow() == null ? null : getTableRow().getItem();
                    if (item != null) {
                        openDetailsDrawer(item);
                    }
                });
                editBtn.setOnAction(e -> {
                    Exam item = getTableRow() == null ? null : getTableRow().getItem();
                    if (item != null) {
                        openEditDrawer(item);
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || getTableRow() == null || getTableRow().getItem() == null ? null : box);
            }
        });
    }

    private void configureForm() {
        candidateCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Candidate c) {
                if (c == null) return "";
                return c.getFirstName() + " " + c.getLastName() + " (" + c.getJmbg() + ")";
            }

            @Override
            public Candidate fromString(String s) {
                return null;
            }
        });

        candidateCombo.valueProperty().addListener((obs, oldVal, selectedCandidate) -> {
            if (selectedCandidate != null) {
                refreshCategoryOptionsForCandidate(selectedCandidate.getCandidateId());
            }
        });

        examTypeCombo.setItems(FXCollections.observableArrayList(ExamType.values()));
        statusCombo.setItems(FXCollections.observableArrayList(ExamStatus.values()));
    }

    private void loadData() {
        try {
            User currentUser = UserSession.getCurrentUser();
            if (currentUser != null) {
                Optional<Instructor> resolved = instructorDAO.findByUserId(currentUser.getUserId());
                currentInstructor = resolved.orElse(null);
            }

            List<Candidate> allCandidates = candidateDAO.findAll();
            candidateMap.clear();
            if (currentInstructor != null) {
                myCandidates = allCandidates.stream()
                        .filter(c -> c.getInstructorId() == currentInstructor.getInstructorId())
                        .toList();
                instructorExams = examService.findByInstructorId(currentInstructor.getInstructorId());
                myLessons = lessonDAO.findByInstructorId(currentInstructor.getInstructorId());
                if (instructorScopeSubtitle != null) {
                    instructorScopeSubtitle.setText("Pregled, praćenje i upravljanje ispitima vaših kandidata ("
                            + currentInstructor.getFirstName() + " " + currentInstructor.getLastName() + ")");
                }
            } else {
                myCandidates = List.of();
                instructorExams = List.of();
                myLessons = List.of();
                if (addExamButton != null) {
                    addExamButton.setDisable(true);
                }
            }

            for (Candidate c : myCandidates) {
                candidateMap.put(c.getCandidateId(), c);
            }

            loadMedicalStatuses(currentUser);

            allCategories = examService.findAllCategories();
            candidateCategories = examService.findCandidateCategories();
            candidateCombo.setItems(FXCollections.observableArrayList(myCandidates));

            List<String> catCodes = new ArrayList<>();
            catCodes.add("Sve kategorije");
            allCategories.stream()
                    .map(ExamDAO.CategoryOption::categoryCode)
                    .distinct()
                    .forEach(catCodes::add);
            categoryFilter.setItems(FXCollections.observableArrayList(catCodes));
            if (categoryFilter.getValue() == null) {
                categoryFilter.setValue("Sve kategorije");
            }

            updateSummaryAndSpotlight();
            applyFilters();
        } catch (DAOException e) {
            instructorExams = List.of();
            applyFilters();
        }
    }

    private void loadMedicalStatuses(User currentUser) {
        Set<Integer> ids = new LinkedHashSet<>();
        for (Candidate c : myCandidates) {
            ids.add(c.getCandidateId());
        }
        for (Exam exam : instructorExams) {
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
            Integer instrId = currentInstructor != null ? currentInstructor.getInstructorId() : null;
            List<CandidateDocumentSummary> summaries = documentService.findCandidateDocumentsForUser(currentUser, instrId);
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

    private void updateSummaryAndSpotlight() {
        ExamService.ExamSummary summary = examService.computeSummary(instructorExams);
        totalExamsLabel.setText(String.valueOf(summary.totalExams()));
        upcomingExamsLabel.setText(String.valueOf(summary.scheduledCount() + summary.postponedCount()));
        passedExamsLabel.setText(String.valueOf(summary.passedCount()));
        failedExamsLabel.setText(String.valueOf(summary.failedCount()));

        LocalDateTime nowCutoff = LocalDateTime.now().minusHours(1);
        Optional<Exam> nextExam = instructorExams.stream()
                .filter(e -> e.getStatus() == ExamStatus.SCHEDULED && e.getExamDate() != null)
                .filter(e -> !e.getExamDate().isBefore(nowCutoff))
                .min(Comparator.comparing(Exam::getExamDate));

        if (nextExam.isEmpty()) {
            nextExam = instructorExams.stream()
                    .filter(e -> e.getStatus() == ExamStatus.SCHEDULED && e.getExamDate() != null)
                    .min(Comparator.comparing(Exam::getExamDate));
        }

        if (nextExam.isPresent()) {
            Exam upcoming = nextExam.get();
            upcomingExam = upcoming;
            upcomingTitleLabel.setText(safeText(upcoming.getCandidateName(), "Kandidat")
                    + " — " + (upcoming.getExamType() != null ? upcoming.getExamType().getBadgeLabel() : "Ispit")
                    + " (" + safeText(upcoming.getCategoryCode(), "B") + ")");
            String loc = extractLocation(upcoming);
            upcomingDescriptionLabel.setText("Lokacija: " + loc + " • Pokušaj #" + upcoming.getAttemptNumber());
            upcomingDateLabel.setText(upcoming.getExamDate().format(DATE_TIME_FORMAT));
            if (upcomingLocationPill != null) {
                upcomingLocationPill.setText(loc);
                upcomingLocationPill.setVisible(true);
                upcomingLocationPill.setManaged(true);
            }
            if (upcomingMedicalBadge != null) {
                styleMedicalBadge(upcomingMedicalBadge, upcoming.getCandidateId(), safeText(upcoming.getCandidateName(), "Kandidat"));
                upcomingMedicalBadge.setVisible(true);
                upcomingMedicalBadge.setManaged(true);
            }
        } else {
            upcomingExam = null;
            upcomingTitleLabel.setText("Trenutno nema zakazanih ispita");
            upcomingDescriptionLabel.setText("Kada evidentirate novi ispit, njegovi detalji će biti prikazani ovdje.");
            upcomingDateLabel.setText("—");
            if (upcomingLocationPill != null) {
                upcomingLocationPill.setVisible(false);
                upcomingLocationPill.setManaged(false);
            }
            if (upcomingMedicalBadge != null) {
                upcomingMedicalBadge.setVisible(false);
                upcomingMedicalBadge.setManaged(false);
            }
        }
    }

    private void applyFilters() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(BS_LOCALE);
        String selectedCat = categoryFilter.getValue();
        String selectedTypeLabel = typeFilter.getValue();
        String selectedResultLabel = resultFilter.getValue();

        ExamType typeObj = (selectedTypeLabel == null || "Sve vrste".equals(selectedTypeLabel))
                ? null
                : ExamType.fromDisplayName(selectedTypeLabel).orElse(null);
        ExamStatus statusObj = (selectedResultLabel == null || "Svi rezultati".equals(selectedResultLabel))
                ? null
                : ExamStatus.fromLabel(selectedResultLabel).orElse(null);

        filteredExams = instructorExams.stream()
                .filter(exam -> {
                    if (query.isEmpty()) return true;
                    return containsIgnoreCase(exam.getCandidateName(), query)
                            || containsIgnoreCase(exam.getCandidateJmbg(), query)
                            || containsIgnoreCase(exam.getCategoryCode(), query)
                            || containsIgnoreCase(exam.getNotes(), query);
                })
                .filter(exam -> selectedCat == null || "Sve kategorije".equals(selectedCat)
                        || selectedCat.equalsIgnoreCase(exam.getCategoryCode()))
                .filter(exam -> typeObj == null || exam.getExamType() == typeObj)
                .filter(exam -> statusObj == null || exam.getStatus() == statusObj)
                .toList();

        recordedCountBadge.setText(filteredExams.size() + " evidentiranih");
        renderPage();
    }

    private void renderPage() {
        int total = filteredExams.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / PAGE_SIZE));
        if (currentPage > totalPages) {
            currentPage = totalPages;
        }
        if (currentPage < 1) {
            currentPage = 1;
        }

        int fromIdx = (currentPage - 1) * PAGE_SIZE;
        int toIdx = Math.min(fromIdx + PAGE_SIZE, total);
        tableItems.setAll(total == 0 ? List.of() : filteredExams.subList(fromIdx, toIdx));

        if (total == 0) {
            paginationInfoLabel.setText("Prikazano 0 od 0 ispita");
        } else {
            paginationInfoLabel.setText("Prikazano " + (fromIdx + 1) + "–" + toIdx + " od " + total + " ispita");
        }

        prevPageButton.setDisable(currentPage <= 1);
        nextPageButton.setDisable(currentPage >= totalPages);

        pageNumbersBox.getChildren().clear();
        for (int p = 1; p <= totalPages; p++) {
            final int targetPage = p;
            Button pageBtn = new Button(String.valueOf(p));
            pageBtn.getStyleClass().add("page-button");
            if (p == currentPage) {
                pageBtn.getStyleClass().add("page-button-active");
            }
            pageBtn.setOnAction(e -> {
                currentPage = targetPage;
                renderPage();
            });
            pageNumbersBox.getChildren().add(pageBtn);
        }
    }

    @FXML
    private void clearFilters() {
        searchField.clear();
        categoryFilter.setValue("Sve kategorije");
        typeFilter.setValue("Sve vrste");
        resultFilter.setValue("Svi rezultati");
        currentPage = 1;
        applyFilters();
    }

    @FXML
    private void prevPage() {
        if (currentPage > 1) {
            currentPage--;
            renderPage();
        }
    }

    @FXML
    private void nextPage() {
        int totalPages = Math.max(1, (int) Math.ceil((double) filteredExams.size() / PAGE_SIZE));
        if (currentPage < totalPages) {
            currentPage++;
            renderPage();
        }
    }

    @FXML
    private void openNewExamDrawer() {
        if (currentInstructor == null || myCandidates.isEmpty()) {
            return;
        }
        editingExam = null;
        drawerTitleLabel.setText("Evidentiraj ispit");
        drawerSubtitleLabel.setText("Zakažite novi termin ili upišite rezultat ispita za vašeg kandidata.");
        saveExamButton.setText("Sačuvaj ispit");

        candidateCombo.setDisable(false);
        candidateCombo.setValue(myCandidates.get(0));
        refreshCategoryOptionsForCandidate(myCandidates.get(0).getCandidateId());
        examTypeCombo.setValue(ExamType.THEORY);
        examDatePicker.setValue(LocalDate.now().plusDays(1));
        examTimeField.setText("09:00");
        locationField.setText("Ispitni centar Zenica");
        statusCombo.setValue(ExamStatus.SCHEDULED);
        attemptField.setText("1");
        scoreField.clear();
        notesArea.clear();
        hideFormError();

        showOverlaySubview(true);
    }

    private void openEditDrawer(Exam exam) {
        editingExam = exam;
        drawerTitleLabel.setText("Uredi informacije o ispitu");
        drawerSubtitleLabel.setText("Ažurirajte termin, mjesto ispita, ostvarene bodove ili status.");
        saveExamButton.setText("Sačuvaj izmjene");

        Candidate candidate = candidateMap.get(exam.getCandidateId());
        if (candidate != null) {
            candidateCombo.setValue(candidate);
            refreshCategoryOptionsForCandidate(candidate.getCandidateId());
        }
        candidateCombo.setDisable(false);

        categoryCombo.getItems().stream()
                .filter(c -> c.categoryId() == exam.getCategoryId())
                .findFirst()
                .ifPresent(categoryCombo::setValue);

        examTypeCombo.setValue(exam.getExamType() != null ? exam.getExamType() : ExamType.THEORY);
        if (exam.getExamDate() != null) {
            examDatePicker.setValue(exam.getExamDate().toLocalDate());
            examTimeField.setText(exam.getExamDate().format(TIME_FORMAT));
        } else {
            examDatePicker.setValue(LocalDate.now());
            examTimeField.setText("09:00");
        }

        locationField.setText(extractLocation(exam));
        statusCombo.setValue(exam.getStatus() != null ? exam.getStatus() : ExamStatus.SCHEDULED);
        attemptField.setText(String.valueOf(Math.max(1, exam.getAttemptNumber())));
        scoreField.setText(exam.getScore() != null ? exam.getScore().stripTrailingZeros().toPlainString() : "");
        notesArea.setText(extractPlainNotes(exam));
        hideFormError();

        showOverlaySubview(true);
    }

    private void openDetailsDrawer(Exam exam) {
        activeDetailsExam = exam;
        detailCandidateLabel.setText(safeText(exam.getCandidateName(), "Nepoznat kandidat"));
        detailMetaLabel.setText("JMBG: " + safeText(exam.getCandidateJmbg(), "—") + " • Pokušaj #" + exam.getAttemptNumber());
        detailTypeLabel.setText(exam.getExamType() != null ? exam.getExamType().getDisplayName() : "—");
        detailCategoryLabel.setText("Kategorija " + safeText(exam.getCategoryCode(), "B"));
        detailDateLabel.setText(exam.getExamDate() != null ? exam.getExamDate().format(DATE_TIME_FORMAT) : "—");
        detailLocationLabel.setText(extractLocation(exam));
        detailAttemptLabel.setText("Pokušaj #" + Math.max(1, exam.getAttemptNumber()));

        ExamStatus status = exam.getStatus() != null ? exam.getStatus() : ExamStatus.SCHEDULED;
        detailStatusBadge.setText(status.getLabel());
        detailStatusBadge.getStyleClass().removeAll("pill-scheduled", "pill-passed", "pill-failed", "pill-postponed");
        detailStatusBadge.getStyleClass().add(switch (status) {
            case SCHEDULED -> "pill-scheduled";
            case PASSED -> "pill-passed";
            case FAILED -> "pill-failed";
            case POSTPONED -> "pill-postponed";
        });

        if (exam.getScore() != null) {
            double pct = Math.max(0.0, Math.min(100.0, exam.getScore().doubleValue()));
            detailScoreLabel.setText(exam.getScore().stripTrailingZeros().toPlainString() + " / 100");
            detailScoreBar.setProgress(pct / 100.0);
        } else {
            detailScoreLabel.setText("Nije ocijenjeno");
            detailScoreBar.setProgress(0.0);
        }

        long completedTheory = myLessons.stream()
                .filter(l -> l.getCandidateId() == exam.getCandidateId()
                        && l.getLessonType() == LessonType.THEORY
                        && l.getLessonStatus() == LessonStatus.COMPLETED)
                .count();
        long completedPractical = myLessons.stream()
                .filter(l -> l.getCandidateId() == exam.getCandidateId()
                        && l.getLessonType() == LessonType.PRACTICAL
                        && l.getLessonStatus() == LessonStatus.COMPLETED)
                .count();
        detailReadinessLabel.setText(completedTheory + " teorija • " + completedPractical + " vožnja (završeni časovi)");

        String plainNotes = extractPlainNotes(exam);
        detailNotesLabel.setText(plainNotes.isBlank() ? "Nema dodatnih napomena." : plainNotes);
        if (detailMedicalBadge != null) {
            styleMedicalBadge(detailMedicalBadge, exam.getCandidateId(), safeText(exam.getCandidateName(), "Kandidat"));
        }

        showOverlayView(detailsView);
    }

    @FXML
    private void openUpcomingMedicalPreview() {
        if (upcomingExam != null) {
            openMedicalPreviewForCandidate(upcomingExam.getCandidateId(), safeText(upcomingExam.getCandidateName(), "Kandidat"));
        }
    }

    @FXML
    private void openDetailsMedicalPreview() {
        if (activeDetailsExam != null) {
            openMedicalPreviewForCandidate(activeDetailsExam.getCandidateId(), safeText(activeDetailsExam.getCandidateName(), "Kandidat"));
        }
    }

    private void openMedicalPreviewForCandidate(int candidateId, String candidateName) {
        Document doc = medicalDocsByCandidate.get(candidateId);
        if (doc == null) {
            try {
                doc = documentService.findCandidateMedicalDocument(candidateId).orElse(null);
            } catch (Exception ignored) {
            }
        }
        activeMedicalDocument = doc;

        medPreviewCandidateLabel.setText(safeText(candidateName, "Kandidat"));
        medPreviewSubtitleLabel.setText("Pregled ljekarskog uvjerenja prije ispita");
        medPreviewImageView.setVisible(false);
        medPreviewImageView.setManaged(false);
        medPreviewTextArea.setVisible(false);
        medPreviewTextArea.setManaged(false);
        medPreviewExternalHintBox.setVisible(false);
        medPreviewExternalHintBox.setManaged(false);

        medPreviewStatusBadge.getStyleClass().removeAll("med-badge-ok", "med-badge-missing");

        if (doc != null) {
            medPreviewStatusBadge.setText("Ljekarsko: Dostavljeno");
            medPreviewStatusBadge.getStyleClass().add("med-badge-ok");
            String sourceText = "EMAIL_IMAP".equalsIgnoreCase(doc.getSource()) ? "E-mail (IMAP)" : "Ručno pohranjeno";
            medPreviewSourceBadge.setText(sourceText);
            medPreviewDocTitleLabel.setText(safeText(doc.getTitle(), "Ljekarsko uvjerenje"));
            medPreviewFileMetaLabel.setText(safeText(doc.getFileName(), "dokument")
                    + " • " + doc.getFormattedSize()
                    + (doc.getUploadedAt() != null ? " • " + doc.getUploadedAt().format(DATE_TIME_FORMAT) : ""));
            medPreviewDescLabel.setText(safeText(doc.getDescription(), "Dokument povezan sa profilom kandidata."));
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
                    medPreviewHintDescLabel.setText("Kliknite na 'Otvori u pregledniku' za trenutni prikaz ljekarskog uvjerenja.");
                    medPreviewExternalHintBox.setVisible(true);
                    medPreviewExternalHintBox.setManaged(true);
                }
            } catch (Exception ex) {
                medPreviewHintTitleLabel.setText("Ljekarsko uvjerenje evidentirano");
                medPreviewHintDescLabel.setText("Dokument možete otvoriti u vanjskom pregledniku ili preuzeti.");
                medPreviewExternalHintBox.setVisible(true);
                medPreviewExternalHintBox.setManaged(true);
            }
        } else if (Boolean.TRUE.equals(medicalChecklistByCandidate.get(candidateId))) {
            medPreviewStatusBadge.setText("Ljekarsko: Dostavljeno");
            medPreviewStatusBadge.getStyleClass().add("med-badge-ok");
            medPreviewSourceBadge.setText("Evidencija kandidata");
            medPreviewDocTitleLabel.setText("Ljekarsko uvjerenje potvrđeno u evidenciji");
            medPreviewFileMetaLabel.setText("Fizički / papirni dokument bez digitalnog priloga");
            medPreviewDescLabel.setText("Administrator je označio da je kandidat predao ljekarsko uvjerenje. Za digitalni pregled priložite PDF ili sliku u modulu Dokumentacije.");
            medPreviewDownloadBtn.setDisable(true);
            medPreviewOpenBtn.setDisable(true);
            medPreviewHintTitleLabel.setText("Potvrđeno u papirnoj evidenciji");
            medPreviewHintDescLabel.setText("Nema priložene PDF ili slikovne datoteke za pregled.");
            medPreviewExternalHintBox.setVisible(true);
            medPreviewExternalHintBox.setManaged(true);
        } else {
            medPreviewStatusBadge.setText("Nedostaje ljekarsko");
            medPreviewStatusBadge.getStyleClass().add("med-badge-missing");
            medPreviewSourceBadge.setText("Potrebna dostava");
            medPreviewDocTitleLabel.setText("Ljekarsko uvjerenje još nije dostavljeno");
            medPreviewFileMetaLabel.setText("Nema pronađenog dokumenta u bazi niti e-mail prilozima");
            medPreviewDescLabel.setText("Kandidat može poslati skenirano ljekarsko uvjerenje na službeni e-mail autoškole ili ga administrator može učitati na stranici Dokumentacije.");
            medPreviewDownloadBtn.setDisable(true);
            medPreviewOpenBtn.setDisable(true);
            medPreviewHintTitleLabel.setText("Nedostaje ljekarsko uvjerenje");
            medPreviewHintDescLabel.setText("Provjerite dokumentaciju kandidata prije izlaska na ispit.");
            medPreviewExternalHintBox.setVisible(true);
            medPreviewExternalHintBox.setManaged(true);
        }

        showOverlayView(medicalPreviewView);
    }

    @FXML
    private void openMedicalPreviewExternal() {
        if (activeMedicalDocument == null) return;
        try {
            Path temp = documentService.prepareTempFileForOpen(UserSession.getCurrentUser(), activeMedicalDocument);
            HelloApplication.openExternalFile(temp);
        } catch (Exception ignored) {
        }
    }

    @FXML
    private void downloadMedicalPreview() {
        if (activeMedicalDocument == null) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Preuzmi ljekarsko uvjerenje");
        chooser.setInitialFileName(activeMedicalDocument.getFileName());
        Window owner = examOverlay != null && examOverlay.getScene() != null ? examOverlay.getScene().getWindow() : null;
        File target = chooser.showSaveDialog(owner);
        if (target != null) {
            try {
                documentService.exportToDestination(UserSession.getCurrentUser(), activeMedicalDocument, target.toPath());
            } catch (Exception ignored) {
            }
        }
    }

    @FXML
    private void switchDetailsToEdit() {
        if (activeDetailsExam != null) {
            openEditDrawer(activeDetailsExam);
        }
    }

    @FXML
    private void saveExam() {
        if (currentInstructor == null) {
            showFormError("Instruktor nije povezan sa aktivnom sesijom.");
            return;
        }
        Candidate candidate = candidateCombo.getValue();
        if (candidate == null || candidate.getInstructorId() != currentInstructor.getInstructorId()) {
            showFormError("Možete evidentirati ispite isključivo za svoje kandidate.");
            return;
        }
        ExamDAO.CategoryOption category = categoryCombo.getValue();
        if (category == null) {
            showFormError("Odaberite kategoriju ispita.");
            return;
        }

        String combinedNotes = buildCombinedNotes(locationField.getText(), notesArea.getText());
        String error = ExamValidator.validateExam(
                candidate,
                examTypeCombo.getValue(),
                examDatePicker.getValue(),
                examTimeField.getText(),
                statusCombo.getValue(),
                attemptField.getText(),
                scoreField.getText(),
                combinedNotes
        );
        if (error != null) {
            showFormError(error);
            return;
        }

        try {
            LocalTime time = ExamValidator.parseTime(examTimeField.getText());
            int attempt = ExamValidator.parseAttemptNumber(attemptField.getText());
            BigDecimal score = ExamValidator.parseScore(scoreField.getText());

            Exam target = editingExam != null ? editingExam : new Exam();
            target.setCandidateId(candidate.getCandidateId());
            target.setInstructorId(currentInstructor.getInstructorId());
            target.setCategoryId(category.categoryId());
            target.setCategoryCode(category.categoryCode());
            target.setExamType(examTypeCombo.getValue());
            target.setExamDate(LocalDateTime.of(examDatePicker.getValue(), time));
            target.setStatus(statusCombo.getValue());
            target.setAttemptNumber(attempt);
            target.setScore(score);
            target.setNotes(combinedNotes);

            if (editingExam == null) {
                examService.createExam(target);
            } else {
                examService.updateExam(target);
            }

            closeOverlay();
            loadData();
        } catch (DAOException | IllegalArgumentException ex) {
            showFormError(ex.getMessage() != null ? ex.getMessage() : "Greška prilikom spašavanja ispita.");
        }
    }

    @FXML
    private void closeOverlay() {
        if (examOverlay == null || !examOverlay.isVisible()) return;
        FadeTransition fade = new FadeTransition(Duration.millis(150), examOverlay);
        fade.setToValue(0);
        TranslateTransition slide = new TranslateTransition(Duration.millis(170), examDrawerCard);
        slide.setToX(32);
        ParallelTransition close = new ParallelTransition(fade, slide);
        close.setOnFinished(e -> {
            examOverlay.setVisible(false);
            examOverlay.setManaged(false);
            examDrawerCard.setTranslateX(0);
        });
        close.play();
    }

    private void showOverlaySubview(boolean showForm) {
        showOverlayView(showForm ? formView : detailsView);
    }

    private void showOverlayView(VBox targetView) {
        for (VBox view : List.of(formView, detailsView, medicalPreviewView)) {
            if (view != null) {
                boolean active = view == targetView;
                view.setVisible(active);
                view.setManaged(active);
            }
        }

        examOverlay.setManaged(true);
        examOverlay.setOpacity(0);
        examOverlay.setVisible(true);
        examDrawerCard.setTranslateX(32);

        FadeTransition fade = new FadeTransition(Duration.millis(180), examOverlay);
        fade.setFromValue(0);
        fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.millis(230), examDrawerCard);
        slide.setFromX(32);
        slide.setToX(0);
        slide.setInterpolator(Interpolator.SPLINE(0.16, 1.0, 0.30, 1.0));
        new ParallelTransition(fade, slide).play();
    }

    private boolean hasMedicalDelivered(int candidateId) {
        return medicalDocsByCandidate.containsKey(candidateId)
                || Boolean.TRUE.equals(medicalChecklistByCandidate.get(candidateId));
    }

    private void styleMedicalBadge(Button btn, int candidateId, String candidateName) {
        btn.getStyleClass().removeAll("med-badge-ok", "med-badge-missing");
        if (hasMedicalDelivered(candidateId)) {
            btn.setText("Ljekarsko: Dostavljeno");
            btn.getStyleClass().add("med-badge-ok");
        } else {
            btn.setText("Nedostaje ljekarsko");
            btn.getStyleClass().add("med-badge-missing");
        }
        btn.setOnAction(e -> openMedicalPreviewForCandidate(candidateId, candidateName));
    }

    private void playScalePulse(Node node, double scale) {
        ScaleTransition st = new ScaleTransition(Duration.millis(130), node);
        st.setToX(scale);
        st.setToY(scale);
        st.play();
    }

    private void refreshCategoryOptionsForCandidate(int candidateId) {
        List<ExamDAO.CategoryOption> assigned = candidateCategories.getOrDefault(candidateId, allCategories);
        if (assigned.isEmpty()) {
            assigned = allCategories;
        }
        categoryCombo.setItems(FXCollections.observableArrayList(assigned));
        if (!assigned.isEmpty()) {
            categoryCombo.setValue(assigned.get(0));
        }
    }

    private void showFormError(String message) {
        formErrorLabel.setText(message);
        formErrorLabel.setVisible(true);
        formErrorLabel.setManaged(true);
    }

    private void hideFormError() {
        formErrorLabel.setText("");
        formErrorLabel.setVisible(false);
        formErrorLabel.setManaged(false);
    }

    private String buildCombinedNotes(String location, String plainNotes) {
        String loc = location == null ? "" : location.trim();
        String note = plainNotes == null ? "" : plainNotes.trim();
        if (loc.isEmpty()) return note;
        if (note.isEmpty()) return "Mjesto: " + loc;
        return "Mjesto: " + loc + " | " + note;
    }

    private String extractLocation(Exam exam) {
        if (exam == null || exam.getNotes() == null || exam.getNotes().isBlank()) {
            return exam != null && exam.getExamType() == ExamType.PRACTICAL
                    ? "Poligon / Gradska vožnja"
                    : "Ispitni centar";
        }
        String raw = exam.getNotes().trim();
        if (raw.startsWith("Mjesto:")) {
            String after = raw.substring("Mjesto:".length()).trim();
            int pipe = after.indexOf('|');
            return (pipe >= 0 ? after.substring(0, pipe) : after).trim();
        }
        return raw.length() > 36 ? raw.substring(0, 36) + "…" : raw;
    }

    private String extractPlainNotes(Exam exam) {
        if (exam == null || exam.getNotes() == null || exam.getNotes().isBlank()) {
            return "";
        }
        String raw = exam.getNotes().trim();
        if (raw.startsWith("Mjesto:")) {
            int pipe = raw.indexOf('|');
            return pipe >= 0 ? raw.substring(pipe + 1).trim() : "";
        }
        return raw;
    }

    private boolean containsIgnoreCase(String value, String query) {
        return value != null && value.toLowerCase(BS_LOCALE).contains(query);
    }

    private String safeText(String value, String fallback) {
        return (value == null || value.isBlank()) ? fallback : value;
    }

    private void configureHoverEffects() {
        attachKpiHover(kpiTotalCard, "kpi-card-indigo-hover");
        attachKpiHover(kpiUpcomingCard, "kpi-card-amber-hover");
        attachKpiHover(kpiPassedCard, "kpi-card-emerald-hover");
        attachKpiHover(kpiFailedCard, "kpi-card-rose-hover");
        attachSpotlightHover(upcomingSpotlightCard);
        if (addExamButton != null) {
            addExamButton.setOnMouseEntered(e -> playScalePulse(addExamButton, 1.03));
            addExamButton.setOnMouseExited(e -> playScalePulse(addExamButton, 1.0));
        }
    }

    private void attachKpiHover(StackPane card, String hoverClass) {
        if (card == null) return;
        card.setOnMouseEntered(event -> animateKpiHover(card, hoverClass, true));
        card.setOnMouseExited(event -> animateKpiHover(card, hoverClass, false));
    }

    private void animateKpiHover(StackPane card, String hoverClass, boolean hovered) {
        if (hovered) {
            if (!card.getStyleClass().contains(hoverClass)) card.getStyleClass().add(hoverClass);
        } else {
            card.getStyleClass().remove(hoverClass);
        }
        TranslateTransition lift = new TranslateTransition(Duration.millis(170), card);
        lift.setToY(hovered ? -4 : 0);
        lift.setInterpolator(Interpolator.EASE_OUT);
        ScaleTransition scale = new ScaleTransition(Duration.millis(170), card);
        scale.setToX(hovered ? 1.018 : 1.0);
        scale.setToY(hovered ? 1.018 : 1.0);
        scale.setInterpolator(Interpolator.EASE_OUT);
        new ParallelTransition(lift, scale).play();
    }

    private void attachSpotlightHover(Node card) {
        if (card == null) return;
        card.setOnMouseEntered(event -> animateSpotlight(card, true));
        card.setOnMouseExited(event -> animateSpotlight(card, false));
    }

    private void animateSpotlight(Node card, boolean hovered) {
        TranslateTransition lift = new TranslateTransition(Duration.millis(150), card);
        lift.setToY(hovered ? -3 : 0);
        ScaleTransition scale = new ScaleTransition(Duration.millis(150), card);
        scale.setToX(hovered ? 1.015 : 1.0);
        scale.setToY(hovered ? 1.015 : 1.0);
        new ParallelTransition(lift, scale).play();
    }

    private void playEntrance() {
        if (pageContent == null) return;
        List<Node> nodes = new ArrayList<>();
        for (Node child : pageContent.getChildren()) {
            if (child == kpiRow && kpiRow != null) {
                nodes.addAll(kpiRow.getChildren());
            } else {
                nodes.add(child);
            }
        }
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            node.setOpacity(0);
            node.setTranslateY(12);
            FadeTransition fade = new FadeTransition(Duration.millis(260), node);
            fade.setFromValue(0);
            fade.setToValue(1);
            TranslateTransition rise = new TranslateTransition(Duration.millis(260), node);
            rise.setFromY(12);
            rise.setToY(0);
            rise.setInterpolator(Interpolator.SPLINE(0.16, 1.0, 0.30, 1.0));
            ParallelTransition pt = new ParallelTransition(fade, rise);
            pt.setDelay(Duration.millis(i * 42L));
            pt.play();
        }
    }
}
