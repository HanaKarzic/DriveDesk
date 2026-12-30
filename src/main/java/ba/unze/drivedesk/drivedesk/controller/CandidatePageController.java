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
import ba.unze.drivedesk.drivedesk.model.TrainingStatus;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.service.DocumentService;
import ba.unze.drivedesk.drivedesk.service.ExamService;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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

public class CandidatePageController {

    private static final int PAGE_SIZE = 8;
    private static final int TARGET_PRACTICAL_LESSONS = 35;
    private static final Locale BS_LOCALE = Locale.forLanguageTag("bs-BA");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy. HH:mm");
    private static final Interpolator SPRING_OUT = Interpolator.SPLINE(0.16, 1.0, 0.30, 1.0);

    public enum ReadinessBadge {
        READY("Spreman za ispit", "status-badge-green"),
        COMPLETED("Završio obuku", "status-badge-green"),
        IN_PROGRESS("U obuci", "status-badge-orange"),
        MISSING_MEDICAL("Nedostaje ljekarsko", "status-badge-red"),
        DROPPED("Odustao", "status-badge-red");

        private final String label;
        private final String styleClass;

        ReadinessBadge(String label, String styleClass) {
            this.label = label;
            this.styleClass = styleClass;
        }

        public String getLabel() {
            return label;
        }

        public String getStyleClass() {
            return styleClass;
        }
    }

    public static class CandidateRow {
        final Candidate candidate;
        final String fullName;
        final String initials;
        final String instructorName;
        final String categoryCode;
        final List<ExamDAO.CategoryOption> categoryOptions;
        final int completedTheory;
        final int completedPractical;
        final boolean hasMedical;
        final Document medicalDocument;
        final CandidateDocumentSummary docSummary;
        final List<Exam> exams;
        final ReadinessBadge readiness;

        CandidateRow(Candidate candidate,
                     String fullName,
                     String initials,
                     String instructorName,
                     String categoryCode,
                     List<ExamDAO.CategoryOption> categoryOptions,
                     int completedTheory,
                     int completedPractical,
                     boolean hasMedical,
                     Document medicalDocument,
                     CandidateDocumentSummary docSummary,
                     List<Exam> exams,
                     ReadinessBadge readiness) {
            this.candidate = candidate;
            this.fullName = fullName;
            this.initials = initials;
            this.instructorName = instructorName;
            this.categoryCode = categoryCode;
            this.categoryOptions = categoryOptions;
            this.completedTheory = completedTheory;
            this.completedPractical = completedPractical;
            this.hasMedical = hasMedical;
            this.medicalDocument = medicalDocument;
            this.docSummary = docSummary;
            this.exams = exams;
            this.readiness = readiness;
        }
    }

    private final CandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();
    private final LessonDAO lessonDAO = new MySQLLessonDAO();
    private final ExamService examService = new ExamService();
    private final DocumentService documentService = new DocumentService();

    private final ObservableList<CandidateRow> tableItems = FXCollections.observableArrayList();
    private List<CandidateRow> allRows = List.of();
    private List<CandidateRow> filteredRows = List.of();
    private List<Instructor> allInstructors = List.of();
    private List<ExamDAO.CategoryOption> allCategories = List.of();

    private User currentUser;
    private boolean isAdmin;
    private Integer currentInstructorId;
    private int currentPage = 1;
    private CandidateRow dossierRow;
    private CandidateRow pendingDeleteRow;
    private PauseTransition toastAutoHide;

    // Main layout & hero
    @FXML private VBox pageContent;
    @FXML private Node heroBannerCard;
    @FXML private HBox kpiCardsRow;
    @FXML private Node filterBarCard;
    @FXML private Node tableCard;
    @FXML private Label pageHeadingLabel;
    @FXML private Label pageSubtitleLabel;
    @FXML private Label totalCountBadge;
    @FXML private Label roleAccessBadge;
    @FXML private Button newCandidateButton;
    @FXML private Button exportCsvButton;

    // Toast
    @FXML private HBox toastBanner;
    @FXML private Label toastTitleLabel;
    @FXML private Label toastMessageLabel;

    // 4 KPI Cards
    @FXML private StackPane kpiTotalCard;
    @FXML private StackPane kpiReadyCard;
    @FXML private StackPane kpiMissingMedCard;
    @FXML private StackPane kpiPassRateCard;
    @FXML private Label totalLabel;
    @FXML private Label readyLabel;
    @FXML private Label missingMedicalLabel;
    @FXML private Label passRateLabel;
    @FXML private Label totalFootLabel;
    @FXML private Label readyFootLabel;
    @FXML private Label missingMedicalFootLabel;
    @FXML private Label passRateFootLabel;

    // Filters
    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private ComboBox<String> statusFilter;
    @FXML private ComboBox<String> medicalFilter;
    @FXML private VBox instructorFilterBox;
    @FXML private ComboBox<String> instructorFilter;
    @FXML private Button clearFiltersButton;

    // Table & pagination
    @FXML private TableView<CandidateRow> candidatesTable;
    @FXML private TableColumn<CandidateRow, CandidateRow> colCandidate;
    @FXML private TableColumn<CandidateRow, String> colJmbg;
    @FXML private TableColumn<CandidateRow, String> colCategory;
    @FXML private TableColumn<CandidateRow, String> colInstructor;
    @FXML private TableColumn<CandidateRow, CandidateRow> colLessons;
    @FXML private TableColumn<CandidateRow, CandidateRow> colMedical;
    @FXML private TableColumn<CandidateRow, CandidateRow> colStatus;
    @FXML private TableColumn<CandidateRow, Void> colActions;

    @FXML private Label pageInfoLabel;
    @FXML private Button prevPageBtn;
    @FXML private HBox pageNumbersBox;
    @FXML private Button nextPageBtn;

    // Form Drawer Overlay
    @FXML private StackPane candidateOverlay;
    @FXML private Region candidateBackdrop;
    @FXML private VBox candidateDrawer;
    @FXML private CandidateDialogController candidateDialogController;

    // Dossier Drawer Overlay
    @FXML private StackPane detailsOverlay;
    @FXML private VBox detailsDrawer;
    @FXML private Label dossierAvatarLabel;
    @FXML private Label dossierNameLabel;
    @FXML private Label dossierJmbgLabel;
    @FXML private Label dossierStatusBadge;
    @FXML private Label dossierCategoryBadge;
    @FXML private Label dossierPhoneLabel;
    @FXML private Label dossierEmailLabel;
    @FXML private Label dossierAddressLabel;
    @FXML private Label dossierInstructorLabel;
    @FXML private Label dossierBirthDateLabel;
    @FXML private Label dossierPriceLabel;
    @FXML private Label dossierTheoryLabel;
    @FXML private Label dossierPracticalLabel;
    @FXML private ProgressBar dossierPracticalBar;
    @FXML private VBox dossierDocsBox;
    @FXML private Button dossierOpenMedicalBtn;
    @FXML private VBox dossierExamsBox;
    @FXML private Button dossierEditBtn;

    // Delete confirmation overlay
    @FXML private StackPane deleteConfirmOverlay;
    @FXML private VBox deleteConfirmCard;
    @FXML private Label deleteConfirmNameLabel;

    @FXML
    private void initialize() {
        resolveSessionContext();
        hideOverlaysImmediately();
        configureHeaderAndPermissions();
        configureFilters();
        configureTable();
        configureHoverEffects();

        if (candidateDialogController != null) {
            candidateDialogController.setOnClose(this::closeCandidateDialog);
            candidateDialogController.setOnSaved(saved -> {
                refreshAllData();
                showToast("Kandidat sačuvan",
                        safe(saved.getFirstName()) + " " + safe(saved.getLastName()) + " je ažuriran u evidenciji.");
            });
        }

        refreshAllData();
        playEntranceAnimations();
    }

    private void resolveSessionContext() {
        currentUser = UserSession.getCurrentUser();
        isAdmin = currentUser != null && currentUser.getRoleName() != null
                && currentUser.getRoleName().equalsIgnoreCase("ADMIN");
        currentInstructorId = null;

        try {
            allInstructors = instructorDAO.findAll();
        } catch (DAOException e) {
            allInstructors = List.of();
        }
        try {
            allCategories = examService.findAllCategories();
        } catch (DAOException e) {
            allCategories = List.of();
        }

        if (currentUser != null && !isAdmin) {
            currentInstructorId = allInstructors.stream()
                    .filter(i -> i.getUserId() == currentUser.getUserId())
                    .map(Instructor::getInstructorId)
                    .findFirst()
                    .orElse(null);
            if (currentInstructorId == null) {
                try {
                    currentInstructorId = instructorDAO.findByUserId(currentUser.getUserId())
                            .map(Instructor::getInstructorId)
                            .orElse(null);
                } catch (DAOException ignored) {
                }
            }
        }
    }

    private void hideOverlaysImmediately() {
        for (Node overlay : new Node[]{candidateOverlay, detailsOverlay, deleteConfirmOverlay, toastBanner}) {
            if (overlay != null) {
                overlay.setVisible(false);
                overlay.setManaged(false);
            }
        }
    }

    private void configureHeaderAndPermissions() {
        if (roleAccessBadge != null) {
            roleAccessBadge.getStyleClass().removeAll("role-pill-admin", "role-pill-instructor");
            if (isAdmin) {
                roleAccessBadge.setText("ADMIN");
                roleAccessBadge.getStyleClass().add("role-pill-admin");
            } else {
                roleAccessBadge.setText("INSTRUKTOR");
                roleAccessBadge.getStyleClass().add("role-pill-instructor");
            }
        }
        if (!isAdmin) {
            if (pageHeadingLabel != null) pageHeadingLabel.setText("Moji kandidati");
            if (pageSubtitleLabel != null) {
                pageSubtitleLabel.setText("Pregled dodijeljenih kandidata, statusa ljekarskog uvjerenja i spremnosti za ispit");
            }
            if (instructorFilterBox != null) {
                instructorFilterBox.setVisible(false);
                instructorFilterBox.setManaged(false);
            }
            if (colInstructor != null) {
                colInstructor.setVisible(false);
            }
        } else {
            if (pageHeadingLabel != null) pageHeadingLabel.setText("Evidencija kandidata");
            if (pageSubtitleLabel != null) {
                pageSubtitleLabel.setText("Centralni pregled svih kandidata, napretka obuke, ljekarskih uvjerenja i prolaznosti");
            }
        }

        if (candidateDialogController != null) {
            List<Instructor> selectableInstructors = isAdmin || currentInstructorId == null
                    ? allInstructors
                    : allInstructors.stream().filter(i -> i.getInstructorId() == currentInstructorId).toList();
            candidateDialogController.configureOptions(
                    selectableInstructors,
                    allCategories,
                    currentInstructorId,
                    !isAdmin && currentInstructorId != null
            );
        }
    }

    private void configureFilters() {
        if (categoryFilter != null) {
            List<String> cats = new ArrayList<>();
            cats.add("Sve kategorije");
            for (ExamDAO.CategoryOption opt : allCategories) {
                cats.add(opt.categoryCode());
            }
            if (cats.size() == 1) {
                cats.addAll(List.of("A", "B", "C", "C1", "D"));
            }
            categoryFilter.setItems(FXCollections.observableArrayList(cats));
            categoryFilter.setValue("Sve kategorije");
            categoryFilter.valueProperty().addListener((obs, o, n) -> applyFilters());
        }

        if (statusFilter != null) {
            statusFilter.setItems(FXCollections.observableArrayList(
                    "Svi statusi",
                    ReadinessBadge.READY.getLabel(),
                    ReadinessBadge.IN_PROGRESS.getLabel(),
                    ReadinessBadge.MISSING_MEDICAL.getLabel(),
                    ReadinessBadge.COMPLETED.getLabel(),
                    ReadinessBadge.DROPPED.getLabel()
            ));
            statusFilter.setValue("Svi statusi");
            statusFilter.valueProperty().addListener((obs, o, n) -> applyFilters());
        }

        if (medicalFilter != null) {
            medicalFilter.setItems(FXCollections.observableArrayList(
                    "Svi dokumenti",
                    "Dostavljeno ljekarsko",
                    "Nedostaje ljekarsko"
            ));
            medicalFilter.setValue("Svi dokumenti");
            medicalFilter.valueProperty().addListener((obs, o, n) -> applyFilters());
        }

        if (instructorFilter != null && isAdmin) {
            List<String> instNames = new ArrayList<>();
            instNames.add("Svi instruktori");
            for (Instructor inst : allInstructors) {
                instNames.add((safe(inst.getFirstName()) + " " + safe(inst.getLastName())).trim());
            }
            instructorFilter.setItems(FXCollections.observableArrayList(instNames));
            instructorFilter.setValue("Svi instruktori");
            instructorFilter.valueProperty().addListener((obs, o, n) -> applyFilters());
        }

        if (searchField != null) {
            searchField.textProperty().addListener((obs, o, n) -> applyFilters());
        }
    }

    private void configureTable() {
        if (candidatesTable == null) {
            return;
        }
        candidatesTable.setItems(tableItems);
        candidatesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        candidatesTable.setFixedCellSize(60);

        candidatesTable.setRowFactory(tv -> {
            TableRow<CandidateRow> row = new TableRow<>();
            row.setOnMouseEntered(e -> {
                if (!row.isEmpty()) {
                    ScaleTransition st = new ScaleTransition(Duration.millis(120), row);
                    st.setToX(1.003);
                    st.setToY(1.003);
                    st.play();
                }
            });
            row.setOnMouseExited(e -> {
                if (!row.isEmpty()) {
                    ScaleTransition st = new ScaleTransition(Duration.millis(120), row);
                    st.setToX(1.0);
                    st.setToY(1.0);
                    st.play();
                }
            });
            row.itemProperty().addListener((obs, prev, next) -> {
                if (next != null && prev != next) {
                    row.setOpacity(0);
                    row.setTranslateY(6);
                    FadeTransition fade = new FadeTransition(Duration.millis(210), row);
                    fade.setFromValue(0);
                    fade.setToValue(1);
                    TranslateTransition move = new TranslateTransition(Duration.millis(210), row);
                    move.setFromY(6);
                    move.setToY(0);
                    int idx = Math.max(0, row.getIndex());
                    ParallelTransition pt = new ParallelTransition(fade, move);
                    pt.setDelay(Duration.millis(Math.min(idx, 8) * 24L));
                    pt.play();
                }
            });
            return row;
        });

        colCandidate.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue()));
        colCandidate.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(CandidateRow item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                StackPane avatar = new StackPane();
                avatar.getStyleClass().addAll("cand-avatar", "cand-avatar-" + (Math.abs(item.candidate.getCandidateId()) % 5));
                Label initLbl = new Label(item.initials);
                initLbl.getStyleClass().add("cand-avatar-text");
                avatar.getChildren().add(initLbl);

                Label nameLbl = new Label(item.fullName);
                nameLbl.getStyleClass().add("cand-name-primary");
                String contactSub = !safe(item.candidate.getPhone()).isEmpty()
                        ? safe(item.candidate.getPhone())
                        : (!safe(item.candidate.getEmail()).isEmpty() ? safe(item.candidate.getEmail()) : "Bez kontakta");
                Label subLbl = new Label(contactSub);
                subLbl.getStyleClass().add("cand-name-sub");

                VBox textCol = new VBox(2, nameLbl, subLbl);
                textCol.setAlignment(Pos.CENTER_LEFT);
                HBox box = new HBox(10, avatar, textCol);
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
                setText(null);
            }
        });

        colJmbg.setCellValueFactory(data -> new SimpleStringProperty(safe(data.getValue().candidate.getJmbg())));
        colJmbg.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String jmbg, boolean empty) {
                super.updateItem(jmbg, empty);
                if (empty || jmbg == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label lbl = new Label(jmbg);
                lbl.getStyleClass().add("cell-mono");
                setGraphic(lbl);
                setText(null);
            }
        });

        colCategory.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().categoryCode));
        colCategory.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String cat, boolean empty) {
                super.updateItem(cat, empty);
                if (empty || cat == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label badge = new Label(cat);
                badge.getStyleClass().add("category-pill");
                HBox wrap = new HBox(badge);
                wrap.setAlignment(Pos.CENTER_LEFT);
                setGraphic(wrap);
                setText(null);
            }
        });

        if (colInstructor != null) {
            colInstructor.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().instructorName));
        }

        colLessons.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue()));
        colLessons.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(CandidateRow item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label top = new Label(item.completedPractical + " / " + TARGET_PRACTICAL_LESSONS + " vožnja");
                top.getStyleClass().add("lessons-main-text");
                Label sub = new Label("Teorija: " + item.completedTheory + " održanih");
                sub.getStyleClass().add("cand-name-sub");
                VBox box = new VBox(2, top, sub);
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
                setText(null);
            }
        });

        colMedical.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue()));
        colMedical.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(CandidateRow item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Button badge = new Button(item.hasMedical ? "Dostavljeno" : "Nedostaje");
                badge.getStyleClass().add("med-pill");
                badge.getStyleClass().add(item.hasMedical ? "med-pill-ok" : "med-pill-missing");
                badge.setOnAction(e -> {
                    if (item.medicalDocument != null) {
                        openExternalDocument(item.medicalDocument);
                    } else {
                        openDossier(item);
                    }
                });
                HBox wrap = new HBox(badge);
                wrap.setAlignment(Pos.CENTER_LEFT);
                setGraphic(wrap);
                setText(null);
            }
        });

        colStatus.setCellValueFactory(data -> new SimpleObjectProperty<>(data.getValue()));
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(CandidateRow item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label badge = new Label(item.readiness.getLabel());
                badge.getStyleClass().addAll("status-pill", item.readiness.getStyleClass());
                HBox wrap = new HBox(badge);
                wrap.setAlignment(Pos.CENTER_LEFT);
                setGraphic(wrap);
                setText(null);
            }
        });

        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button detailsBtn = new Button("Detalji");
            private final Button editBtn = new Button("Uredi");
            private final Button deleteBtn = new Button("Obriši");
            private final HBox box = new HBox(6, detailsBtn, editBtn, deleteBtn);

            {
                box.setAlignment(Pos.CENTER);
                detailsBtn.getStyleClass().addAll("row-action-btn", "row-action-details");
                editBtn.getStyleClass().addAll("row-action-btn", "row-action-edit");
                deleteBtn.getStyleClass().addAll("row-action-btn", "row-action-delete");

                attachButtonScaleHover(detailsBtn);
                attachButtonScaleHover(editBtn);
                attachButtonScaleHover(deleteBtn);

                detailsBtn.setOnAction(e -> {
                    CandidateRow row = getTableRow() != null ? getTableRow().getItem() : null;
                    if (row != null) openDossier(row);
                });
                editBtn.setOnAction(e -> {
                    CandidateRow row = getTableRow() != null ? getTableRow().getItem() : null;
                    if (row != null) openEditCandidateDialog(row);
                });
                deleteBtn.setOnAction(e -> {
                    CandidateRow row = getTableRow() != null ? getTableRow().getItem() : null;
                    if (row != null) openDeleteConfirmation(row);
                });
            }

            @Override
            protected void updateItem(Void unused, boolean empty) {
                super.updateItem(unused, empty);
                setGraphic(empty ? null : box);
            }
        });
    }

    private void refreshAllData() {
        try {
            List<Candidate> candidates = isAdmin || currentInstructorId == null
                    ? candidateDAO.findAll()
                    : candidateDAO.findByInstructorId(currentInstructorId);

            Map<Integer, String> instructorNames = new HashMap<>();
            for (Instructor inst : allInstructors) {
                instructorNames.put(inst.getInstructorId(),
                        (safe(inst.getFirstName()) + " " + safe(inst.getLastName())).trim());
            }

            Map<Integer, List<ExamDAO.CategoryOption>> candidateCats;
            try {
                candidateCats = examService.findCandidateCategories();
            } catch (DAOException e) {
                candidateCats = Map.of();
            }

            List<Lesson> lessons;
            try {
                lessons = isAdmin || currentInstructorId == null
                        ? lessonDAO.findAll()
                        : lessonDAO.findByInstructorId(currentInstructorId);
            } catch (DAOException e) {
                lessons = List.of();
            }
            Map<Integer, int[]> lessonCounts = new HashMap<>();
            for (Lesson lesson : lessons) {
                if (lesson.getLessonStatus() == LessonStatus.COMPLETED) {
                    int[] arr = lessonCounts.computeIfAbsent(lesson.getCandidateId(), k -> new int[2]);
                    if (lesson.getLessonType() == LessonType.THEORY) {
                        arr[0]++;
                    } else {
                        arr[1]++;
                    }
                }
            }

            List<Exam> exams;
            try {
                exams = isAdmin || currentInstructorId == null
                        ? examService.findAll()
                        : examService.findByInstructorId(currentInstructorId);
            } catch (DAOException e) {
                exams = List.of();
            }
            Map<Integer, List<Exam>> examsByCandidate = new HashMap<>();
            for (Exam exam : exams) {
                examsByCandidate.computeIfAbsent(exam.getCandidateId(), k -> new ArrayList<>()).add(exam);
            }

            List<Integer> candidateIds = candidates.stream().map(Candidate::getCandidateId).toList();
            Map<Integer, Document> medDocs = Map.of();
            if (!candidateIds.isEmpty()) {
                try {
                    medDocs = documentService.findMedicalDocumentsForCandidates(candidateIds);
                } catch (Exception ignored) {
                }
            }

            Map<Integer, CandidateDocumentSummary> summariesByCandidate = new HashMap<>();
            if (currentUser != null) {
                try {
                    List<CandidateDocumentSummary> summaries = documentService.findCandidateDocumentsForUser(
                            currentUser,
                            isAdmin ? null : currentInstructorId
                    );
                    for (CandidateDocumentSummary s : summaries) {
                        summariesByCandidate.put(s.getCandidateId(), s);
                    }
                } catch (Exception ignored) {
                }
            }

            List<CandidateRow> rows = new ArrayList<>();
            for (Candidate c : candidates) {
                String fullName = (safe(c.getFirstName()) + " " + safe(c.getLastName())).trim();
                String initials = buildInitials(c.getFirstName(), c.getLastName());
                String instName = instructorNames.getOrDefault(c.getInstructorId(), "Instruktor #" + c.getInstructorId());
                List<ExamDAO.CategoryOption> catOpts = candidateCats.getOrDefault(c.getCandidateId(), List.of());
                String catCode = catOpts.isEmpty() ? "B" : catOpts.stream()
                        .map(ExamDAO.CategoryOption::categoryCode)
                        .reduce((a, b) -> a + ", " + b).orElse("B");

                int[] counts = lessonCounts.getOrDefault(c.getCandidateId(), new int[2]);
                int completedTheory = counts[0];
                int completedPractical = counts[1];

                List<Exam> candExams = examsByCandidate.getOrDefault(c.getCandidateId(), List.of());
                Document medDoc = medDocs.get(c.getCandidateId());
                CandidateDocumentSummary summary = summariesByCandidate.get(c.getCandidateId());
                boolean checklistMed = summary != null && summary.getItems().stream()
                        .anyMatch(it -> it.isSubmitted()
                                && it.getDocumentName() != null
                                && it.getDocumentName().toLowerCase(BS_LOCALE).contains("ljekarsko"));
                boolean hasMedical = medDoc != null || checklistMed;

                ReadinessBadge readiness = computeReadiness(c, hasMedical, completedTheory, completedPractical, candExams);

                rows.add(new CandidateRow(
                        c, fullName, initials, instName, catCode, catOpts,
                        completedTheory, completedPractical, hasMedical, medDoc, summary, candExams, readiness
                ));
            }

            allRows = rows;
            updateKpis(rows, exams);
            applyFilters();
        } catch (DAOException e) {
            allRows = List.of();
            filteredRows = List.of();
            tableItems.clear();
            updateKpis(List.of(), List.of());
            showToast("Greška učitavanja", e.getMessage());
        }
    }

    private ReadinessBadge computeReadiness(Candidate c,
                                            boolean hasMedical,
                                            int completedTheory,
                                            int completedPractical,
                                            List<Exam> candExams) {
        if (c.getTrainingStatus() == TrainingStatus.DROPPED) {
            return ReadinessBadge.DROPPED;
        }
        boolean passedPractical = candExams.stream()
                .anyMatch(ex -> ex.getExamType() == ExamType.PRACTICAL && ex.getStatus() == ExamStatus.PASSED);
        if (c.getTrainingStatus() == TrainingStatus.COMPLETED || passedPractical) {
            return ReadinessBadge.COMPLETED;
        }
        if (!hasMedical) {
            return ReadinessBadge.MISSING_MEDICAL;
        }
        if (completedPractical >= 10 || completedTheory >= 5) {
            return ReadinessBadge.READY;
        }
        return ReadinessBadge.IN_PROGRESS;
    }

    private void updateKpis(List<CandidateRow> rows, List<Exam> scopedExams) {
        int total = rows.size();
        int ready = (int) rows.stream()
                .filter(r -> r.readiness == ReadinessBadge.READY || r.readiness == ReadinessBadge.COMPLETED)
                .count();
        int missingMed = (int) rows.stream()
                .filter(r -> !r.hasMedical && r.candidate.getTrainingStatus() != TrainingStatus.DROPPED)
                .count();

        int passedExams = 0;
        int evaluatedExams = 0;
        for (Exam exam : scopedExams) {
            if (exam.getStatus() == ExamStatus.PASSED) {
                passedExams++;
                evaluatedExams++;
            } else if (exam.getStatus() == ExamStatus.FAILED) {
                evaluatedExams++;
            }
        }
        double passRate = evaluatedExams > 0 ? (passedExams * 100.0) / evaluatedExams : 0.0;

        if (totalLabel != null) totalLabel.setText(String.valueOf(total));
        if (readyLabel != null) readyLabel.setText(String.valueOf(ready));
        if (missingMedicalLabel != null) missingMedicalLabel.setText(String.valueOf(missingMed));
        if (passRateLabel != null) passRateLabel.setText(String.format(BS_LOCALE, "%.1f%%", passRate));

        if (totalCountBadge != null) totalCountBadge.setText(total + " ukupno");
        if (totalFootLabel != null) totalFootLabel.setText(isAdmin ? "Registrovano u autoškoli" : "Dodijeljeno Vama");
        if (readyFootLabel != null) readyFootLabel.setText("Kompletna dokumentacija i obuka");
        if (missingMedicalFootLabel != null) missingMedicalFootLabel.setText("Potrebna dostava uvjerenja");
        if (passRateFootLabel != null) {
            passRateFootLabel.setText(evaluatedExams == 0
                    ? "Nema ocijenjenih ispita"
                    : passedExams + " od " + evaluatedExams + " ocijenjenih");
        }
    }

    private void applyFilters() {
        String query = searchField == null || searchField.getText() == null
                ? "" : searchField.getText().trim().toLowerCase(BS_LOCALE);
        String cat = categoryFilter != null ? categoryFilter.getValue() : null;
        String status = statusFilter != null ? statusFilter.getValue() : null;
        String med = medicalFilter != null ? medicalFilter.getValue() : null;
        String inst = (isAdmin && instructorFilter != null) ? instructorFilter.getValue() : null;

        filteredRows = allRows.stream()
                .filter(r -> query.isEmpty()
                        || r.fullName.toLowerCase(BS_LOCALE).contains(query)
                        || safe(r.candidate.getJmbg()).toLowerCase(BS_LOCALE).contains(query)
                        || safe(r.candidate.getPhone()).toLowerCase(BS_LOCALE).contains(query)
                        || safe(r.candidate.getEmail()).toLowerCase(BS_LOCALE).contains(query))
                .filter(r -> cat == null || "Sve kategorije".equals(cat) || r.categoryCode.contains(cat))
                .filter(r -> status == null || "Svi statusi".equals(status) || r.readiness.getLabel().equals(status))
                .filter(r -> {
                    if (med == null || "Svi dokumenti".equals(med)) return true;
                    if ("Dostavljeno ljekarsko".equals(med)) return r.hasMedical;
                    return !r.hasMedical;
                })
                .filter(r -> inst == null || "Svi instruktori".equals(inst) || r.instructorName.equals(inst))
                .toList();

        currentPage = 1;
        renderCurrentPage();
    }

    private void renderCurrentPage() {
        int total = filteredRows.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / PAGE_SIZE));
        currentPage = Math.min(Math.max(1, currentPage), totalPages);

        int fromIdx = (currentPage - 1) * PAGE_SIZE;
        int toIdx = Math.min(fromIdx + PAGE_SIZE, total);
        tableItems.setAll(total == 0 ? List.of() : filteredRows.subList(fromIdx, toIdx));

        if (pageInfoLabel != null) {
            if (total == 0) {
                pageInfoLabel.setText("Prikazano 0 od 0 kandidata");
            } else {
                pageInfoLabel.setText("Prikazano " + (fromIdx + 1) + "–" + toIdx + " od " + total + " kandidata");
            }
        }
        if (prevPageBtn != null) prevPageBtn.setDisable(currentPage <= 1);
        if (nextPageBtn != null) nextPageBtn.setDisable(currentPage >= totalPages);

        if (pageNumbersBox != null) {
            pageNumbersBox.getChildren().clear();
            for (int p = 1; p <= totalPages; p++) {
                final int targetPage = p;
                Button btn = new Button(String.valueOf(p));
                btn.getStyleClass().add("page-button");
                if (p == currentPage) {
                    btn.getStyleClass().add("page-active");
                }
                btn.setOnAction(e -> {
                    currentPage = targetPage;
                    renderCurrentPage();
                });
                pageNumbersBox.getChildren().add(btn);
            }
        }
    }

    @FXML
    private void prevPage() {
        if (currentPage > 1) {
            currentPage--;
            renderCurrentPage();
        }
    }

    @FXML
    private void nextPage() {
        int totalPages = Math.max(1, (int) Math.ceil((double) filteredRows.size() / PAGE_SIZE));
        if (currentPage < totalPages) {
            currentPage++;
            renderCurrentPage();
        }
    }

    @FXML
    private void clearFilters() {
        if (searchField != null) searchField.clear();
        if (categoryFilter != null) categoryFilter.setValue("Sve kategorije");
        if (statusFilter != null) statusFilter.setValue("Svi statusi");
        if (medicalFilter != null) medicalFilter.setValue("Svi dokumenti");
        if (instructorFilter != null && isAdmin) instructorFilter.setValue("Svi instruktori");
        applyFilters();
    }

    @FXML
    private void openCandidateDialog() {
        if (candidateDialogController != null) {
            candidateDialogController.prepareNewCandidate(currentInstructorId);
        }
        showDrawer(candidateOverlay, candidateDrawer);
    }

    private void openEditCandidateDialog(CandidateRow row) {
        if (candidateDialogController != null) {
            candidateDialogController.prepareEditCandidate(row.candidate, row.categoryOptions);
        }
        showDrawer(candidateOverlay, candidateDrawer);
    }

    @FXML
    private void closeCandidateDialog() {
        hideDrawer(candidateOverlay, candidateDrawer);
    }

    private void openDossier(CandidateRow row) {
        this.dossierRow = row;
        if (detailsOverlay == null || detailsDrawer == null) {
            return;
        }
        if (dossierAvatarLabel != null) dossierAvatarLabel.setText(row.initials);
        if (dossierNameLabel != null) dossierNameLabel.setText(row.fullName);
        if (dossierJmbgLabel != null) dossierJmbgLabel.setText("JMBG: " + safe(row.candidate.getJmbg()));
        if (dossierStatusBadge != null) {
            dossierStatusBadge.setText(row.readiness.getLabel());
            dossierStatusBadge.getStyleClass().removeAll("status-badge-green", "status-badge-orange", "status-badge-red");
            dossierStatusBadge.getStyleClass().add(row.readiness.getStyleClass());
        }
        if (dossierCategoryBadge != null) dossierCategoryBadge.setText("Kategorija " + row.categoryCode);
        if (dossierPhoneLabel != null) dossierPhoneLabel.setText(orDash(row.candidate.getPhone()));
        if (dossierEmailLabel != null) dossierEmailLabel.setText(orDash(row.candidate.getEmail()));
        if (dossierAddressLabel != null) dossierAddressLabel.setText(orDash(row.candidate.getAddress()));
        if (dossierInstructorLabel != null) dossierInstructorLabel.setText(row.instructorName);
        if (dossierBirthDateLabel != null) {
            dossierBirthDateLabel.setText(row.candidate.getDateOfBirth() != null
                    ? row.candidate.getDateOfBirth().format(DATE_FORMAT) : "—");
        }
        if (dossierPriceLabel != null) {
            BigDecimal price = row.candidate.getTotalPrice() != null ? row.candidate.getTotalPrice() : BigDecimal.ZERO;
            dossierPriceLabel.setText(String.format(BS_LOCALE, "%.2f KM", price));
        }

        if (dossierTheoryLabel != null) {
            dossierTheoryLabel.setText(row.completedTheory + " održanih časova");
        }
        if (dossierPracticalLabel != null) {
            dossierPracticalLabel.setText(row.completedPractical + " / " + TARGET_PRACTICAL_LESSONS + " časova");
        }
        if (dossierPracticalBar != null) {
            dossierPracticalBar.setProgress(Math.min(1.0, row.completedPractical / (double) TARGET_PRACTICAL_LESSONS));
        }

        if (dossierOpenMedicalBtn != null) {
            boolean hasDigitalMed = row.medicalDocument != null;
            dossierOpenMedicalBtn.setVisible(hasDigitalMed);
            dossierOpenMedicalBtn.setManaged(hasDigitalMed);
        }

        if (dossierDocsBox != null) {
            dossierDocsBox.getChildren().clear();
            if (row.docSummary != null && !row.docSummary.getItems().isEmpty()) {
                for (CandidateDocumentItem item : row.docSummary.getItems()) {
                    HBox docLine = new HBox(8);
                    docLine.setAlignment(Pos.CENTER_LEFT);
                    docLine.getStyleClass().add("dossier-item-row");
                    Label name = new Label(item.getDocumentName());
                    name.getStyleClass().add("dossier-item-title");
                    Region sp = new Region();
                    HBox.setHgrow(sp, Priority.ALWAYS);
                    boolean ok = item.isSubmitted()
                            || (row.medicalDocument != null
                            && item.getDocumentName() != null
                            && item.getDocumentName().toLowerCase(BS_LOCALE).contains("ljekarsko"));
                    Label status = new Label(ok ? "Dostavljeno" : "Nedostaje");
                    status.getStyleClass().addAll("med-pill", ok ? "med-pill-ok" : "med-pill-missing");
                    docLine.getChildren().addAll(name, sp, status);
                    dossierDocsBox.getChildren().add(docLine);
                }
            } else {
                Label medInfo = new Label(row.hasMedical
                        ? "Ljekarsko uvjerenje je evidentirano u sistemu."
                        : "Ljekarsko uvjerenje još nije dostavljeno.");
                medInfo.getStyleClass().add("dossier-muted");
                dossierDocsBox.getChildren().add(medInfo);
            }
        }

        if (dossierExamsBox != null) {
            dossierExamsBox.getChildren().clear();
            if (row.exams.isEmpty()) {
                Label none = new Label("Kandidat još nema evidentiranih ispita.");
                none.getStyleClass().add("dossier-muted");
                dossierExamsBox.getChildren().add(none);
            } else {
                row.exams.stream()
                        .sorted(Comparator.comparing(Exam::getExamDate, Comparator.nullsLast(Comparator.reverseOrder())))
                        .forEach(ex -> {
                            HBox examLine = new HBox(8);
                            examLine.setAlignment(Pos.CENTER_LEFT);
                            examLine.getStyleClass().add("dossier-item-row");
                            String typeStr = ex.getExamType() != null ? ex.getExamType().getBadgeLabel() : "Ispit";
                            String dateStr = ex.getExamDate() != null ? ex.getExamDate().format(DATE_TIME_FORMAT) : "—";
                            Label title = new Label(typeStr + " (" + safe(ex.getCategoryCode()) + ") • " + dateStr);
                            title.getStyleClass().add("dossier-item-title");
                            Region sp = new Region();
                            HBox.setHgrow(sp, Priority.ALWAYS);
                            String resText = ex.getStatus() != null ? ex.getStatus().getLabel() : "Zakazan";
                            if (ex.getScore() != null) {
                                resText += " (" + ex.getScore().stripTrailingZeros().toPlainString() + ")";
                            }
                            Label st = new Label(resText);
                            String cls = ex.getStatus() == ExamStatus.PASSED ? "status-badge-green"
                                    : (ex.getStatus() == ExamStatus.FAILED ? "status-badge-red" : "status-badge-orange");
                            st.getStyleClass().addAll("status-pill", cls);
                            examLine.getChildren().addAll(title, sp, st);
                            dossierExamsBox.getChildren().add(examLine);
                        });
            }
        }

        showDrawer(detailsOverlay, detailsDrawer);
    }

    @FXML
    private void closeDossier() {
        hideDrawer(detailsOverlay, detailsDrawer);
    }

    @FXML
    private void editFromDossier() {
        CandidateRow target = dossierRow;
        closeDossier();
        if (target != null) {
            openEditCandidateDialog(target);
        }
    }

    @FXML
    private void openDossierMedicalFile() {
        if (dossierRow != null && dossierRow.medicalDocument != null) {
            openExternalDocument(dossierRow.medicalDocument);
        }
    }

    private void openExternalDocument(Document doc) {
        if (doc == null || currentUser == null) return;
        try {
            Path temp = documentService.prepareTempFileForOpen(currentUser, doc);
            HelloApplication.openExternalFile(temp);
        } catch (Exception ex) {
            showToast("Otvaranje dokumenta", "Nije moguće otvoriti dokument: " + ex.getMessage());
        }
    }

    private void openDeleteConfirmation(CandidateRow row) {
        this.pendingDeleteRow = row;
        if (deleteConfirmNameLabel != null) {
            deleteConfirmNameLabel.setText(row.fullName + " (" + safe(row.candidate.getJmbg()) + ")");
        }
        if (deleteConfirmOverlay != null && deleteConfirmCard != null) {
            deleteConfirmOverlay.setOpacity(0);
            deleteConfirmOverlay.setVisible(true);
            deleteConfirmOverlay.setManaged(true);
            deleteConfirmCard.setScaleX(0.94);
            deleteConfirmCard.setScaleY(0.94);
            FadeTransition f = new FadeTransition(Duration.millis(170), deleteConfirmOverlay);
            f.setToValue(1);
            ScaleTransition s = new ScaleTransition(Duration.millis(190), deleteConfirmCard);
            s.setToX(1);
            s.setToY(1);
            s.setInterpolator(SPRING_OUT);
            new ParallelTransition(f, s).play();
        }
    }

    @FXML
    private void cancelDeleteCandidate() {
        if (deleteConfirmOverlay != null) {
            deleteConfirmOverlay.setVisible(false);
            deleteConfirmOverlay.setManaged(false);
        }
        pendingDeleteRow = null;
    }

    @FXML
    private void confirmDeleteCandidate() {
        if (pendingDeleteRow == null) {
            cancelDeleteCandidate();
            return;
        }
        CandidateRow target = pendingDeleteRow;
        cancelDeleteCandidate();
        try {
            candidateDAO.deleteById(target.candidate.getCandidateId());
            refreshAllData();
            showToast("Kandidat obrisan", target.fullName + " je uklonjen iz evidencije.");
        } catch (DAOException ex) {
            showToast("Brisanje nije moguće", ex.getMessage());
        }
    }

    @FXML
    private void exportCandidatesCsv() {
        if (filteredRows.isEmpty()) {
            showToast("Izvoz CSV", "Nema kandidata u trenutnom prikazu za izvoz.");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Sačuvaj evidenciju kandidata (CSV)");
        chooser.setInitialFileName("DriveDesk_Kandidati.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV fajl", "*.csv"));
        Window owner = pageContent != null && pageContent.getScene() != null ? pageContent.getScene().getWindow() : null;
        File file = chooser.showSaveDialog(owner);
        if (file == null) return;

        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("Ime i prezime;JMBG;Telefon;E-mail;Kategorija;Instruktor;Teorija;Voznja;Ljekarsko;Status\n");
        for (CandidateRow r : filteredRows) {
            sb.append(csv(r.fullName)).append(';')
              .append(csv(r.candidate.getJmbg())).append(';')
              .append(csv(r.candidate.getPhone())).append(';')
              .append(csv(r.candidate.getEmail())).append(';')
              .append(csv(r.categoryCode)).append(';')
              .append(csv(r.instructorName)).append(';')
              .append(r.completedTheory).append(';')
              .append(r.completedPractical).append(';')
              .append(r.hasMedical ? "Dostavljeno" : "Nedostaje").append(';')
              .append(csv(r.readiness.getLabel())).append('\n');
        }
        try {
            Files.writeString(file.toPath(), sb.toString(), StandardCharsets.UTF_8);
            showToast("CSV izvezen", "Sačuvano " + filteredRows.size() + " kandidata u " + file.getName());
        } catch (IOException ex) {
            showToast("Greška pri izvozu", ex.getMessage());
        }
    }

    private void showDrawer(StackPane overlay, VBox drawer) {
        if (overlay == null || drawer == null) return;
        overlay.setOpacity(0);
        overlay.setManaged(true);
        overlay.setVisible(true);
        drawer.setTranslateX(40);

        FadeTransition fade = new FadeTransition(Duration.millis(190), overlay);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setInterpolator(Interpolator.EASE_OUT);

        TranslateTransition slide = new TranslateTransition(Duration.millis(260), drawer);
        slide.setFromX(40);
        slide.setToX(0);
        slide.setInterpolator(SPRING_OUT);
        new ParallelTransition(fade, slide).play();
    }

    private void hideDrawer(StackPane overlay, VBox drawer) {
        if (overlay == null || !overlay.isVisible() || drawer == null) return;
        FadeTransition fade = new FadeTransition(Duration.millis(150), overlay);
        fade.setToValue(0);
        TranslateTransition slide = new TranslateTransition(Duration.millis(170), drawer);
        slide.setToX(40);
        slide.setInterpolator(Interpolator.EASE_IN);
        ParallelTransition out = new ParallelTransition(fade, slide);
        out.setOnFinished(e -> {
            overlay.setVisible(false);
            overlay.setManaged(false);
            drawer.setTranslateX(0);
        });
        out.play();
    }

    private void showToast(String title, String message) {
        if (toastBanner == null) return;
        if (toastTitleLabel != null) toastTitleLabel.setText(title);
        if (toastMessageLabel != null) toastMessageLabel.setText(message);

        toastBanner.setOpacity(0);
        toastBanner.setTranslateY(12);
        toastBanner.setVisible(true);
        toastBanner.setManaged(true);

        FadeTransition f = new FadeTransition(Duration.millis(220), toastBanner);
        f.setToValue(1);
        TranslateTransition t = new TranslateTransition(Duration.millis(220), toastBanner);
        t.setToY(0);
        t.setInterpolator(SPRING_OUT);
        new ParallelTransition(f, t).play();

        if (toastAutoHide != null) toastAutoHide.stop();
        toastAutoHide = new PauseTransition(Duration.seconds(4.2));
        toastAutoHide.setOnFinished(e -> hideToast());
        toastAutoHide.play();
    }

    @FXML
    private void hideToast() {
        if (toastBanner == null || !toastBanner.isVisible()) return;
        FadeTransition f = new FadeTransition(Duration.millis(180), toastBanner);
        f.setToValue(0);
        f.setOnFinished(e -> {
            toastBanner.setVisible(false);
            toastBanner.setManaged(false);
        });
        f.play();
    }

    private void playEntranceAnimations() {
        List<Node> nodes = new ArrayList<>();
        if (heroBannerCard != null) nodes.add(heroBannerCard);
        if (kpiTotalCard != null) nodes.add(kpiTotalCard);
        if (kpiReadyCard != null) nodes.add(kpiReadyCard);
        if (kpiMissingMedCard != null) nodes.add(kpiMissingMedCard);
        if (kpiPassRateCard != null) nodes.add(kpiPassRateCard);
        if (filterBarCard != null) nodes.add(filterBarCard);
        if (tableCard != null) nodes.add(tableCard);

        for (int i = 0; i < nodes.size(); i++) {
            Node n = nodes.get(i);
            n.setOpacity(0);
            n.setTranslateY(14);
            FadeTransition fade = new FadeTransition(Duration.millis(270), n);
            fade.setFromValue(0);
            fade.setToValue(1);
            TranslateTransition rise = new TranslateTransition(Duration.millis(270), n);
            rise.setFromY(14);
            rise.setToY(0);
            rise.setInterpolator(SPRING_OUT);
            ParallelTransition intro = new ParallelTransition(fade, rise);
            intro.setDelay(Duration.millis(i * 42L));
            intro.play();
        }
    }

    private void configureHoverEffects() {
        for (StackPane card : List.of(kpiTotalCard, kpiReadyCard, kpiMissingMedCard, kpiPassRateCard)) {
            if (card != null) attachCardHover(card);
        }
        for (Button btn : List.of(newCandidateButton, exportCsvButton, clearFiltersButton)) {
            if (btn != null) attachButtonScaleHover(btn);
        }
    }

    private void attachCardHover(Node card) {
        card.setOnMouseEntered(e -> {
            TranslateTransition lift = new TranslateTransition(Duration.millis(150), card);
            lift.setToY(-3);
            ScaleTransition scale = new ScaleTransition(Duration.millis(150), card);
            scale.setToX(1.015);
            scale.setToY(1.015);
            new ParallelTransition(lift, scale).play();
        });
        card.setOnMouseExited(e -> {
            TranslateTransition lift = new TranslateTransition(Duration.millis(150), card);
            lift.setToY(0);
            ScaleTransition scale = new ScaleTransition(Duration.millis(150), card);
            scale.setToX(1.0);
            scale.setToY(1.0);
            new ParallelTransition(lift, scale).play();
        });
    }

    private void attachButtonScaleHover(Button btn) {
        btn.setOnMouseEntered(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(120), btn);
            st.setToX(1.03);
            st.setToY(1.03);
            st.play();
        });
        btn.setOnMouseExited(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(120), btn);
            st.setToX(1.0);
            st.setToY(1.0);
            st.play();
        });
    }

    private String buildInitials(String first, String last) {
        String a = !safe(first).isEmpty() ? safe(first).substring(0, 1).toUpperCase(BS_LOCALE) : "";
        String b = !safe(last).isEmpty() ? safe(last).substring(0, 1).toUpperCase(BS_LOCALE) : "";
        String res = a + b;
        return res.isEmpty() ? "?" : res;
    }

    private String safe(String val) {
        return val == null ? "" : val.trim();
    }

    private String orDash(String val) {
        String s = safe(val);
        return s.isEmpty() ? "—" : s;
    }

    private String csv(String val) {
        String s = safe(val).replace("\"", "\"\"");
        return "\"" + s + "\"";
    }
}
