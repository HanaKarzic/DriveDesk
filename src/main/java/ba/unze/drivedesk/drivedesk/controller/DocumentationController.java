package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.HelloApplication;
import ba.unze.drivedesk.drivedesk.dao.CandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.DAOException;
import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentItem;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentSummary;
import ba.unze.drivedesk.drivedesk.model.Document;
import ba.unze.drivedesk.drivedesk.model.DocumentCategory;
import ba.unze.drivedesk.drivedesk.model.DocumentVisibility;
import ba.unze.drivedesk.drivedesk.model.ImapSettings;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.service.DocumentService;
import ba.unze.drivedesk.drivedesk.service.EmailDocumentCollectorService;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import ba.unze.drivedesk.drivedesk.util.PdfDocumentGenerator;
import ba.unze.drivedesk.drivedesk.validation.DocumentValidator;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.DragEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Files;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class DocumentationController {

    private static final int PAGE_SIZE = 8;
    private static final Locale BS_LOCALE = Locale.forLanguageTag("bs-BA");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final Interpolator SPRING_OUT = Interpolator.SPLINE(0.16, 1.0, 0.30, 1.0);

    private final DocumentService documentService = new DocumentService();
    private final EmailDocumentCollectorService emailCollectorService = new EmailDocumentCollectorService();
    private final CandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();

    private User currentUser;
    private boolean isAdmin;
    private boolean canManageDocs;
    private Integer currentInstructorId;
    private ImapSettings imapSettings;
    private ScheduledExecutorService emailScheduler;
    private PauseTransition toastAutoHide;

    // Repository state
    private final ObservableList<Document> tableItems = FXCollections.observableArrayList();
    private List<Document> allAccessibleDocs = List.of();
    private List<Document> filteredDocs = List.of();
    private List<Candidate> allCandidates = List.of();
    private int currentPage = 1;
    private Document editingDocument;
    private Document previewingDocument;
    private Document pendingDeleteDocument;
    private Path selectedUploadFile;

    // Candidate checklist state
    private List<CandidateDocumentSummary> candidateSummaries = List.of();
    private CandidateDocumentSummary selectedCandidateSummary;

    // Header & Tabs
    @FXML private VBox pageContent;
    @FXML private Node heroBannerCard;
    @FXML private HBox kpiCardsRow;
    @FXML private HBox categoryPillsBar;
    @FXML private HBox candidateFilterPillsBar;
    @FXML private Node filterBarCard;
    @FXML private Node tableContainerCard;
    private String activeCategoryPill = "Sve kategorije";
    private String activeCandidateFilter = "Svi";
    @FXML private Label pageHeadingLabel;
    @FXML private Label totalCountBadge;
    @FXML private Label roleAccessBadge;
    @FXML private Button repoTabButton;
    @FXML private Button candidatesTabButton;
    @FXML private Button imapSettingsButton;
    @FXML private Button checkEmailsButton;
    @FXML private Button exportCsvButton;
    @FXML private Button addDocumentButton;

    // Toast notification
    @FXML private HBox toastBanner;
    @FXML private Label toastTitleLabel;
    @FXML private Label toastMessageLabel;

    // Repository View
    @FXML private VBox repositoryView;
    @FXML private Label kpiTotalDocsLabel;
    @FXML private Label kpiInstructorDocsLabel;
    @FXML private Node kpiAdminOnlyCard;
    @FXML private Label kpiAdminOnlyDocsLabel;
    @FXML private Label kpiPdfDocsLabel;

    @FXML private TextField docSearchField;
    @FXML private ComboBox<String> docCategoryFilter;
    @FXML private ComboBox<String> docFormatFilter;
    @FXML private ComboBox<String> docVisibilityFilter;
    @FXML private Button clearDocFiltersButton;

    @FXML private TableView<Document> documentsTable;
    @FXML private TableColumn<Document, Document> docTitleColumn;
    @FXML private TableColumn<Document, DocumentCategory> docCategoryColumn;
    @FXML private TableColumn<Document, Document> docFormatColumn;
    @FXML private TableColumn<Document, String> docCandidateColumn;
    @FXML private TableColumn<Document, DocumentVisibility> docVisibilityColumn;
    @FXML private TableColumn<Document, String> docDateColumn;
    @FXML private TableColumn<Document, Void> docActionsColumn;

    @FXML private Label docPaginationInfo;
    @FXML private Button docPrevPageBtn;
    @FXML private HBox docPageNumbersBox;
    @FXML private Button docNextPageBtn;

    // Candidate Documentation View
    @FXML private VBox candidateDocsView;
    @FXML private Label totalLabel;
    @FXML private Label completeLabel;
    @FXML private Label incompleteLabel;
    @FXML private Label missingLabel;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private VBox candidatesList;
    @FXML private Label listCountLabel;
    @FXML private Label candidateAvatarLabel;
    @FXML private Label candidateNameLabel;
    @FXML private Label candidateInfoLabel;
    @FXML private Label docCountLabel;
    @FXML private ProgressBar docProgress;
    @FXML private VBox checklistContainer;
    @FXML private TextField noteField;
    @FXML private Button cancelButton;
    @FXML private Button saveButton;

    // Overlay & Subviews
    @FXML private StackPane documentOverlay;
    @FXML private Region overlayBackdrop;
    @FXML private VBox drawerCard;

    @FXML private VBox formView;
    @FXML private Label formTitleLabel;
    @FXML private Label formSubtitleLabel;
    @FXML private Button pickFileButton;
    @FXML private Label selectedFileLabel;
    @FXML private TextField docTitleField;
    @FXML private ComboBox<DocumentCategory> docCategoryCombo;
    @FXML private ComboBox<DocumentVisibility> docVisibilityCombo;
    @FXML private ComboBox<Candidate> docCandidateCombo;
    @FXML private TextArea docDescriptionArea;
    @FXML private Label formErrorLabel;
    @FXML private Button saveDocButton;
    @FXML private VBox filePickerBox;

    @FXML private VBox previewView;
    @FXML private Label previewTitleLabel;
    @FXML private Label previewMetaLabel;
    @FXML private Label previewCategoryBadge;
    @FXML private Label previewVisibilityBadge;
    @FXML private Label previewDescriptionLabel;
    @FXML private ImageView previewImageView;
    @FXML private TextArea previewTextArea;
    @FXML private VBox previewExternalHintBox;
    @FXML private Button previewOpenExternalBtn;
    @FXML private Button previewDownloadBtn;

    @FXML private VBox deleteView;
    @FXML private Label deleteDocSummaryLabel;

    @FXML private VBox imapSettingsView;
    @FXML private TextField imapHostField;
    @FXML private TextField imapPortField;
    @FXML private TextField imapEmailField;
    @FXML private PasswordField imapPasswordField;
    @FXML private CheckBox imapSslCheckBox;
    @FXML private CheckBox imapAutoSyncCheckBox;
    @FXML private TextField imapIntervalField;
    @FXML private Label imapErrorLabel;

    @FXML
    private void initialize() {
        if (documentOverlay != null) {
            documentOverlay.setVisible(false);
            documentOverlay.setManaged(false);
        }
        if (toastBanner != null) {
            toastBanner.setVisible(false);
            toastBanner.setManaged(false);
        }

        currentUser = UserSession.getCurrentUser();
        isAdmin = DocumentValidator.isAdmin(currentUser);
        canManageDocs = DocumentValidator.canManageDocuments(currentUser);
        imapSettings = ImapSettings.load();
        resolveInstructorScope();

        applyRolePermissions();
        configureRepositoryFilters();
        configureRepositoryTable();
        configureFormControls();
        configureCandidateFilters();
        configureHoverEffects();

        switchToRepositoryTabImmediate();
        loadRepositoryData();
        loadCandidateChecklistData();
        configureEmailSchedulerLifecycle();
        playEntranceAnimations();
    }

    private void resolveInstructorScope() {
        if (currentUser != null && !isAdmin) {
            try {
                Optional<Instructor> instr = instructorDAO.findByUserId(currentUser.getUserId());
                currentInstructorId = instr.map(Instructor::getInstructorId).orElse(null);
            } catch (DAOException e) {
                currentInstructorId = null;
            }
        } else {
            currentInstructorId = null;
        }
    }

    private void applyRolePermissions() {
        if (addDocumentButton != null) {
            addDocumentButton.setVisible(canManageDocs);
            addDocumentButton.setManaged(canManageDocs);
        }
        if (imapSettingsButton != null) {
            imapSettingsButton.setVisible(canManageDocs);
            imapSettingsButton.setManaged(canManageDocs);
        }
        if (checkEmailsButton != null) {
            checkEmailsButton.setVisible(canManageDocs);
            checkEmailsButton.setManaged(canManageDocs);
        }
        if (docVisibilityFilter != null) {
            docVisibilityFilter.setVisible(isAdmin);
            docVisibilityFilter.setManaged(isAdmin);
        }
        if (kpiAdminOnlyCard != null) {
            kpiAdminOnlyCard.setVisible(true);
            kpiAdminOnlyCard.setManaged(true);
        }
        if (docVisibilityColumn != null) {
            docVisibilityColumn.setVisible(true);
        }
        if (roleAccessBadge != null) {
            roleAccessBadge.setText(isAdmin ? "Administrator • Puna prava" : "Instruktor • Puna dokumentacija");
            roleAccessBadge.getStyleClass().removeAll("role-pill-admin", "role-pill-instructor");
            roleAccessBadge.getStyleClass().add(isAdmin ? "role-pill-admin" : "role-pill-instructor");
        }
        if (saveButton != null) {
            saveButton.setVisible(canManageDocs);
            saveButton.setManaged(canManageDocs);
        }
        if (cancelButton != null) {
            cancelButton.setVisible(canManageDocs);
            cancelButton.setManaged(canManageDocs);
        }
        if (noteField != null) {
            noteField.setEditable(canManageDocs);
        }
    }

    private void configureRepositoryFilters() {
        List<String> categoryNames = new ArrayList<>();
        categoryNames.add("Sve kategorije");
        for (DocumentCategory cat : DocumentCategory.values()) {
            categoryNames.add(cat.getDisplayName());
        }
        docCategoryFilter.setItems(FXCollections.observableArrayList(categoryNames));
        docCategoryFilter.setValue("Sve kategorije");

        docFormatFilter.setItems(FXCollections.observableArrayList(
                "Svi formati",
                "PDF",
                "Office (DOCX/XLSX)",
                "Slike (PNG/JPG)",
                "TXT"
        ));
        docFormatFilter.setValue("Svi formati");

        if (docVisibilityFilter != null) {
            docVisibilityFilter.setItems(FXCollections.observableArrayList(
                    "Sva prava pristupa",
                    DocumentVisibility.ALL_INSTRUCTORS.getBadgeLabel(),
                    DocumentVisibility.ADMIN_ONLY.getBadgeLabel()
            ));
            docVisibilityFilter.setValue("Sva prava pristupa");
            docVisibilityFilter.valueProperty().addListener((o, a, b) -> {
                currentPage = 1;
                applyRepositoryFilters();
            });
        }

        docSearchField.textProperty().addListener((o, a, b) -> {
            currentPage = 1;
            applyRepositoryFilters();
        });
        docCategoryFilter.valueProperty().addListener((o, a, b) -> {
            currentPage = 1;
            applyRepositoryFilters();
        });
        docFormatFilter.valueProperty().addListener((o, a, b) -> {
            currentPage = 1;
            applyRepositoryFilters();
        });
    }

    private void configureRepositoryTable() {
        documentsTable.setItems(tableItems);
        documentsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        documentsTable.setRowFactory(tv -> {
            TableRow<Document> row = new TableRow<>();
            row.setOnMouseEntered(e -> {
                if (!row.isEmpty()) {
                    animateScale(row, 1.003, 120);
                }
            });
            row.setOnMouseExited(e -> animateScale(row, 1.0, 120));
            return row;
        });

        docTitleColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue()));
        docTitleColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Document doc, boolean empty) {
                super.updateItem(doc, empty);
                if (empty || doc == null) {
                    setGraphic(null);
                    return;
                }
                String ext = doc.getFileExtension() == null ? "DOC" : doc.getFileExtension().toUpperCase(Locale.ROOT);
                Label extBadge = new Label(ext.length() > 4 ? ext.substring(0, 4) : ext);
                extBadge.getStyleClass().addAll("doc-file-avatar", switch (ext.toLowerCase(Locale.ROOT)) {
                    case "pdf" -> "doc-avatar-pdf";
                    case "doc", "docx" -> "doc-avatar-word";
                    case "xls", "xlsx" -> "doc-avatar-excel";
                    case "png", "jpg", "jpeg" -> "doc-avatar-img";
                    default -> "doc-avatar-other";
                });

                Label title = new Label(doc.getTitle());
                title.getStyleClass().add("cell-name");
                String sourcePrefix = "EMAIL_IMAP".equalsIgnoreCase(doc.getSource())
                        ? "[E-mail IMAP] "
                        : ("SEED".equalsIgnoreCase(doc.getSource()) ? "[BiH Propis/Obrazac] " : "");
                String metaText = sourcePrefix + doc.getFileName()
                        + (doc.getDescription() != null && !doc.getDescription().isBlank()
                        ? " • " + doc.getDescription()
                        : "");
                Label sub = new Label(metaText);
                sub.getStyleClass().add("cell-muted");
                sub.setWrapText(false);
                VBox textCol = new VBox(2, title, sub);
                HBox.setHgrow(textCol, Priority.ALWAYS);

                HBox wrapper = new HBox(10, extBadge, textCol);
                wrapper.setAlignment(Pos.CENTER_LEFT);
                setGraphic(wrapper);
            }
        });

        docCategoryColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getCategory()));
        docCategoryColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(DocumentCategory cat, boolean empty) {
                super.updateItem(cat, empty);
                if (empty || cat == null) {
                    setGraphic(null);
                    return;
                }
                Label chip = new Label(cat.getShortLabel());
                chip.getStyleClass().add("category-chip");
                setGraphic(chip);
            }
        });

        docFormatColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue()));
        docFormatColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Document doc, boolean empty) {
                super.updateItem(doc, empty);
                if (empty || doc == null) {
                    setGraphic(null);
                    return;
                }
                String ext = doc.getFileExtension() == null ? "DOC" : doc.getFileExtension().toUpperCase(Locale.ROOT);
                Label extPill = new Label(ext);
                extPill.getStyleClass().addAll("pill", switch (ext.toLowerCase(Locale.ROOT)) {
                    case "pdf" -> "pill-red";
                    case "doc", "docx" -> "pill-blue";
                    case "xls", "xlsx" -> "pill-green";
                    case "png", "jpg", "jpeg" -> "pill-purple";
                    default -> "pill-gray";
                });
                Label sizeLabel = new Label(doc.getFormattedSize());
                sizeLabel.getStyleClass().add("cell-muted");
                HBox box = new HBox(6, extPill, sizeLabel);
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
            }
        });

        if (docCandidateColumn != null) {
            docCandidateColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                    cell.getValue().getCandidateName() != null && !cell.getValue().getCandidateName().isBlank()
                            ? cell.getValue().getCandidateName()
                            : "Opći dokument"
            ));
        }

        docVisibilityColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getVisibility()));
        docVisibilityColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(DocumentVisibility vis, boolean empty) {
                super.updateItem(vis, empty);
                if (empty || vis == null) {
                    setGraphic(null);
                    return;
                }
                Label pill = new Label(vis.getBadgeLabel());
                pill.getStyleClass().addAll("pill",
                        vis == DocumentVisibility.ADMIN_ONLY ? "pill-orange" : "pill-green");
                setGraphic(pill);
            }
        });

        docDateColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().getUploadedAt() != null ? cell.getValue().getUploadedAt().format(DATE_FORMAT) : "—"
        ));
        docDateColumn.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String dateText, boolean empty) {
                super.updateItem(dateText, empty);
                Document doc = getTableRow() == null ? null : getTableRow().getItem();
                if (empty || doc == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                String publisher = doc.getUploadedByName() != null && !doc.getUploadedByName().isBlank()
                        ? doc.getUploadedByName()
                        : ("EMAIL_IMAP".equalsIgnoreCase(doc.getSource()) ? "IMAP sistem" : "DriveDesk");
                Label pubLbl = new Label(publisher);
                pubLbl.getStyleClass().add("cell-name");
                Label dateLbl = new Label(dateText != null && !dateText.isBlank() ? dateText : "—");
                dateLbl.getStyleClass().add("cell-muted");
                VBox box = new VBox(1, pubLbl, dateLbl);
                box.setAlignment(Pos.CENTER_LEFT);
                setText(null);
                setGraphic(box);
            }
        });

        docActionsColumn.setCellFactory(col -> new TableCell<>() {
            private final Button openBtn = new Button("Otvori");
            private final Button downloadBtn = new Button("Preuzmi");
            private final Button editBtn = new Button("Uredi");
            private final Button deleteBtn = new Button("Obriši");
            private final HBox box = new HBox(5);

            {
                box.setAlignment(Pos.CENTER);
                openBtn.getStyleClass().addAll("doc-action-btn", "doc-action-open");
                downloadBtn.getStyleClass().addAll("doc-action-btn", "doc-action-download");
                editBtn.getStyleClass().addAll("doc-action-btn", "doc-action-edit");
                deleteBtn.getStyleClass().addAll("doc-action-btn", "doc-action-delete");
                attachButtonHover(openBtn);
                attachButtonHover(downloadBtn);
                attachButtonHover(editBtn);
                attachButtonHover(deleteBtn);

                openBtn.setOnAction(e -> {
                    Document doc = getTableRow() == null ? null : getTableRow().getItem();
                    if (doc != null) openPreviewOverlay(doc);
                });
                downloadBtn.setOnAction(e -> {
                    Document doc = getTableRow() == null ? null : getTableRow().getItem();
                    if (doc != null) handleDownloadDocument(doc);
                });
                editBtn.setOnAction(e -> {
                    Document doc = getTableRow() == null ? null : getTableRow().getItem();
                    if (doc != null && canManageDocs) openEditDocumentOverlay(doc);
                });
                deleteBtn.setOnAction(e -> {
                    Document doc = getTableRow() == null ? null : getTableRow().getItem();
                    if (doc != null && canManageDocs) openDeleteConfirmOverlay(doc);
                });

                box.getChildren().addAll(openBtn, downloadBtn);
                if (canManageDocs) {
                    box.getChildren().addAll(editBtn, deleteBtn);
                }
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || getTableRow() == null || getTableRow().getItem() == null ? null : box);
            }
        });
    }

    private void configureFormControls() {
        docCategoryCombo.setItems(FXCollections.observableArrayList(DocumentCategory.values()));
        docVisibilityCombo.setItems(FXCollections.observableArrayList(DocumentVisibility.values()));
        docCandidateCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Candidate c) {
                if (c == null) return "Opći dokument (bez kandidata)";
                return c.getFirstName() + " " + c.getLastName() + " (" + c.getJmbg() + ")";
            }

            @Override
            public Candidate fromString(String s) {
                return null;
            }
        });
        if (filePickerBox != null) {
            filePickerBox.setOnDragOver(event -> {
                if (canManageDocs && event.getDragboard().hasFiles()) event.acceptTransferModes(TransferMode.COPY);
                event.consume();
            });
            filePickerBox.setOnDragDropped(event -> handleFileDrop(event));
        }
    }

    private void handleFileDrop(DragEvent event) {
        boolean completed = false;
        if (canManageDocs && event.getDragboard().hasFiles()) {
            File file = event.getDragboard().getFiles().get(0);
            try {
                if (Files.size(file.toPath()) > 15L * 1024 * 1024) {
                    showFormError("Datoteka ne može biti veća od 15 MB.");
                } else {
                    selectedUploadFile = file.toPath();
                    selectedFileLabel.setText("Odabrano: " + file.getName() + " (" + formatSize(file.length()) + ")");
                    if (docTitleField.getText() == null || docTitleField.getText().isBlank()) {
                        String name = file.getName();
                        int dot = name.lastIndexOf('.');
                        docTitleField.setText(dot > 0 ? name.substring(0, dot).replace('_', ' ') : name);
                    }
                    hideFormError();
                    completed = true;
                }
            } catch (IOException ex) {
                showFormError("Datoteku nije moguće pročitati.");
            }
        }
        event.setDropCompleted(completed);
        event.consume();
    }

    private void configureCandidateFilters() {
        if (statusFilter != null) {
            statusFilter.setItems(FXCollections.observableArrayList(
                    "Sva dokumentacija",
                    "Kompletna",
                    "Nepotpuna",
                    "Nedostaje"
            ));
            statusFilter.setValue("Sva dokumentacija");
            statusFilter.valueProperty().addListener((o, a, b) -> renderCandidatesList());
        }
        if (searchField != null) {
            searchField.textProperty().addListener((o, a, b) -> renderCandidatesList());
        }
    }

    private void configureHoverEffects() {
        attachButtonHover(addDocumentButton);
        attachButtonHover(checkEmailsButton);
        attachButtonHover(imapSettingsButton);
        attachButtonHover(exportCsvButton);
        attachButtonHover(repoTabButton);
        attachButtonHover(candidatesTabButton);
        attachButtonHover(clearDocFiltersButton);
        attachButtonHover(docPrevPageBtn);
        attachButtonHover(docNextPageBtn);
        attachButtonHover(saveButton);
        attachButtonHover(cancelButton);
        attachCardHover(heroBannerCard, 1.012, -2);
        attachCardHover(filterBarCard, 1.008, -2);
        attachCardHover(tableContainerCard, 1.004, -1);
        if (kpiCardsRow != null) {
            for (Node card : kpiCardsRow.getChildren()) {
                attachCardHover(card);
            }
        }
        if (candidateDocsView != null) {
            for (Node card : candidateDocsView.lookupAll(".kpi-card")) {
                attachCardHover(card);
            }
        }
    }

    private void playEntranceAnimations() {
        if (pageContent == null) return;
        List<Node> targets = new ArrayList<>();
        if (heroBannerCard != null) targets.add(heroBannerCard);
        if (filterBarCard != null) targets.add(filterBarCard);
        if (tableContainerCard != null) targets.add(tableContainerCard);

        for (int i = 0; i < targets.size(); i++) {
            animateFadeSlideIn(targets.get(i), i * 65L);
        }
        if (kpiCardsRow != null) {
            List<Node> kpis = kpiCardsRow.getChildren();
            for (int i = 0; i < kpis.size(); i++) {
                animateFadeSlideIn(kpis.get(i), 80L + i * 55L);
            }
        }
    }

    private void animateFadeSlideIn(Node node, long delayMs) {
        if (node == null) return;
        node.setOpacity(0);
        node.setTranslateY(12);
        FadeTransition fade = new FadeTransition(Duration.millis(260), node);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setInterpolator(SPRING_OUT);

        TranslateTransition slide = new TranslateTransition(Duration.millis(280), node);
        slide.setFromY(12);
        slide.setToY(0);
        slide.setInterpolator(SPRING_OUT);

        ParallelTransition pt = new ParallelTransition(fade, slide);
        pt.setDelay(Duration.millis(delayMs));
        pt.play();
    }

    private void attachCardHover(Node card) {
        attachCardHover(card, 1.022, -3);
    }

    private void attachCardHover(Node card, double hoverScale, double liftAmount) {
        if (card == null) return;
        card.setOnMouseEntered(e -> {
            animateScale(card, hoverScale, 160);
            TranslateTransition lift = new TranslateTransition(Duration.millis(160), card);
            lift.setToY(liftAmount);
            lift.setInterpolator(SPRING_OUT);
            lift.play();
        });
        card.setOnMouseExited(e -> {
            animateScale(card, 1.0, 160);
            TranslateTransition settle = new TranslateTransition(Duration.millis(160), card);
            settle.setToY(0);
            settle.setInterpolator(SPRING_OUT);
            settle.play();
        });
    }

    private void attachButtonHover(Node btn) {
        if (btn == null) return;
        btn.setOnMouseEntered(e -> animateScale(btn, 1.03, 140));
        btn.setOnMouseExited(e -> animateScale(btn, 1.0, 140));
        btn.setOnMousePressed(e -> animateScale(btn, 0.96, 70));
        btn.setOnMouseReleased(e -> animateScale(btn, btn.isHover() ? 1.03 : 1.0, 110));
    }

    private void animateScale(Node node, double targetScale, double millis) {
        ScaleTransition st = new ScaleTransition(Duration.millis(millis), node);
        st.setToX(targetScale);
        st.setToY(targetScale);
        st.setInterpolator(SPRING_OUT);
        st.play();
    }

    private void loadRepositoryData() {
        try {
            if (!DocumentService.isStartupSeedDone()) {
                documentService.seedSystemDocumentsIfMissing();
            }
            allAccessibleDocs = documentService.findAccessibleDocuments(currentUser);
            List<Candidate> loadedCandidates = candidateDAO.findAll();
            if (!isAdmin && currentInstructorId != null) {
                allCandidates = loadedCandidates.stream()
                        .filter(c -> c.getInstructorId() == currentInstructorId)
                        .toList();
            } else {
                allCandidates = loadedCandidates;
            }
            List<Candidate> options = new ArrayList<>();
            options.add(null);
            options.addAll(allCandidates);
            docCandidateCombo.setItems(FXCollections.observableArrayList(options));
        } catch (DAOException e) {
            allAccessibleDocs = List.of();
        }
        updateRepositoryKpis();
        applyRepositoryFilters();
    }

    private void updateRepositoryKpis() {
        DocumentService.DocumentSummary summary = documentService.computeSummary(allAccessibleDocs);
        if (kpiTotalDocsLabel != null) {
            kpiTotalDocsLabel.setText(String.valueOf(summary.totalCount()));
        }
        if (kpiInstructorDocsLabel != null) {
            kpiInstructorDocsLabel.setText(String.valueOf(summary.instructorAccessibleCount()));
        }
        if (kpiAdminOnlyDocsLabel != null) {
            long imapCount = allAccessibleDocs.stream()
                    .filter(d -> "EMAIL_IMAP".equalsIgnoreCase(d.getSource()))
                    .count();
            kpiAdminOnlyDocsLabel.setText(isAdmin ? String.valueOf(summary.adminOnlyCount()) : String.valueOf(imapCount));
        }
        if (kpiPdfDocsLabel != null) {
            kpiPdfDocsLabel.setText(String.valueOf(summary.pdfCount()));
        }
        if (totalCountBadge != null) {
            totalCountBadge.setText(summary.totalCount() + " dokumenata");
        }
    }

    @FXML
    private void handleCategoryPill(javafx.event.ActionEvent event) {
        if (!(event.getSource() instanceof Button clicked)) return;
        activeCategoryPill = clicked.getText();
        if (categoryPillsBar != null) {
            for (Node node : categoryPillsBar.getChildren()) {
                if (node instanceof Button b && b.getStyleClass().contains("cat-pill")) {
                    b.getStyleClass().remove("cat-pill-active");
                }
            }
        }
        if (!clicked.getStyleClass().contains("cat-pill-active")) {
            clicked.getStyleClass().add("cat-pill-active");
        }
        currentPage = 1;
        applyRepositoryFilters();
    }

    @FXML
    private void handleCandidateFilterPill(javafx.event.ActionEvent event) {
        if (!(event.getSource() instanceof Button clicked)) return;
        activeCandidateFilter = clicked.getText();
        if (candidateFilterPillsBar != null) {
            for (Node node : candidateFilterPillsBar.getChildren()) {
                if (node instanceof Button b && b.getStyleClass().contains("cand-filter-pill")) {
                    b.getStyleClass().remove("cand-filter-pill-active");
                }
            }
        }
        if (!clicked.getStyleClass().contains("cand-filter-pill-active")) {
            clicked.getStyleClass().add("cand-filter-pill-active");
        }
        renderCandidatesList();
    }

    private void applyRepositoryFilters() {
        String query = docSearchField.getText();
        DocumentCategory cat = "Sve kategorije".equals(docCategoryFilter.getValue())
                ? null
                : DocumentCategory.fromDisplayName(docCategoryFilter.getValue()).orElse(null);

        String fmtSelection = docFormatFilter.getValue();
        String extKey = "svi";
        if ("PDF".equals(fmtSelection)) extKey = "pdf";
        else if ("Office (DOCX/XLSX)".equals(fmtSelection)) extKey = "office";
        else if ("Slike (PNG/JPG)".equals(fmtSelection)) extKey = "slike";
        else if ("TXT".equals(fmtSelection)) extKey = "txt";

        DocumentVisibility vis = null;
        if (isAdmin && docVisibilityFilter != null && !"Sva prava pristupa".equals(docVisibilityFilter.getValue())) {
            vis = DocumentVisibility.fromDisplayName(docVisibilityFilter.getValue()).orElse(null);
        }

        List<Document> base = documentService.filterDocuments(allAccessibleDocs, query, cat, extKey, vis);
        if (activeCategoryPill != null && !"Sve kategorije".equalsIgnoreCase(activeCategoryPill)) {
            base = base.stream().filter(this::matchesCategoryPill).toList();
        }
        filteredDocs = base;
        renderRepositoryPage();
    }

    private boolean matchesCategoryPill(Document doc) {
        if (doc == null || doc.getCategory() == null) return false;
        DocumentCategory cat = doc.getCategory();
        return switch (activeCategoryPill) {
            case "Pravilnici" -> cat == DocumentCategory.PRAVILNICI;
            case "Obrasci" -> cat == DocumentCategory.OBRASCI;
            case "Nastavni" -> cat == DocumentCategory.EVIDENCIJA || cat == DocumentCategory.PRVA_POMOC || cat == DocumentCategory.OSTALO;
            case "Ispitni" -> cat == DocumentCategory.ISPITI;
            case "Kandidati" -> cat == DocumentCategory.DOKUMENTACIJA_KANDIDATA
                    || cat == DocumentCategory.LJEKARSKO_UVJERENJE
                    || cat == DocumentCategory.LICNI_DOKUMENTI;
            default -> true;
        };
    }

    private void renderRepositoryPage() {
        int total = filteredDocs.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / PAGE_SIZE));
        if (currentPage > totalPages) currentPage = totalPages;
        if (currentPage < 1) currentPage = 1;

        int fromIdx = (currentPage - 1) * PAGE_SIZE;
        int toIdx = Math.min(fromIdx + PAGE_SIZE, total);
        tableItems.setAll(total == 0 ? List.of() : filteredDocs.subList(fromIdx, toIdx));

        docPaginationInfo.setText(total == 0
                ? "Prikazano 0 od 0 dokumenata"
                : "Prikazano " + (fromIdx + 1) + "–" + toIdx + " od " + total + " dokumenata");

        docPrevPageBtn.setDisable(currentPage <= 1);
        docNextPageBtn.setDisable(currentPage >= totalPages);

        docPageNumbersBox.getChildren().clear();
        for (int p = 1; p <= totalPages; p++) {
            final int target = p;
            Button btn = new Button(String.valueOf(p));
            btn.getStyleClass().add("page-number");
            if (p == currentPage) {
                btn.getStyleClass().add("page-active");
            }
            attachButtonHover(btn);
            btn.setOnAction(e -> {
                currentPage = target;
                renderRepositoryPage();
            });
            docPageNumbersBox.getChildren().add(btn);
        }
    }

    @FXML
    private void clearRepositoryFilters() {
        docSearchField.clear();
        docCategoryFilter.setValue("Sve kategorije");
        docFormatFilter.setValue("Svi formati");
        if (docVisibilityFilter != null) {
            docVisibilityFilter.setValue("Sva prava pristupa");
        }
        activeCategoryPill = "Sve kategorije";
        if (categoryPillsBar != null) {
            for (Node node : categoryPillsBar.getChildren()) {
                if (node instanceof Button b && b.getStyleClass().contains("cat-pill")) {
                    b.getStyleClass().remove("cat-pill-active");
                    if ("Sve kategorije".equals(b.getText())) {
                        b.getStyleClass().add("cat-pill-active");
                    }
                }
            }
        }
        currentPage = 1;
        applyRepositoryFilters();
    }

    @FXML
    private void prevRepoPage() {
        if (currentPage > 1) {
            currentPage--;
            renderRepositoryPage();
        }
    }

    @FXML
    private void nextRepoPage() {
        int totalPages = Math.max(1, (int) Math.ceil((double) filteredDocs.size() / PAGE_SIZE));
        if (currentPage < totalPages) {
            currentPage++;
            renderRepositoryPage();
        }
    }

    private void switchToRepositoryTabImmediate() {
        repositoryView.setVisible(true);
        repositoryView.setManaged(true);
        candidateDocsView.setVisible(false);
        candidateDocsView.setManaged(false);
        setActiveDocumentationTab(repoTabButton);
    }

    @FXML
    private void switchToRepositoryTab() {
        switchToRepositoryTabImmediate();
        animateFadeSlideIn(repositoryView, 0);
    }

    @FXML
    private void switchToCandidatesTab() {
        repositoryView.setVisible(false);
        repositoryView.setManaged(false);
        candidateDocsView.setVisible(true);
        candidateDocsView.setManaged(true);
        setActiveDocumentationTab(candidatesTabButton);
        animateFadeSlideIn(candidateDocsView, 0);
    }

    private void setActiveDocumentationTab(Button active) {
        if (repoTabButton != null) repoTabButton.getStyleClass().remove("tab-active");
        if (candidatesTabButton != null) candidatesTabButton.getStyleClass().remove("tab-active");
        if (active != null && !active.getStyleClass().contains("tab-active")) active.getStyleClass().add("tab-active");
    }

    // ==================== IMAP EMAIL SYNC & SCHEDULER ====================

    private void configureEmailSchedulerLifecycle() {
        if (pageContent == null) return;
        pageContent.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                stopEmailScheduler();
            } else if (canManageDocs && imapSettings != null && imapSettings.isAutoSyncEnabled() && imapSettings.isConfigured()) {
                startEmailScheduler();
            }
        });
        if (canManageDocs && imapSettings != null && imapSettings.isAutoSyncEnabled() && imapSettings.isConfigured()) {
            startEmailScheduler();
        }
    }

    private synchronized void startEmailScheduler() {
        stopEmailScheduler();
        int minutes = Math.max(1, imapSettings.getIntervalMinutes());
        emailScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "drivedesk-imap-scheduler");
            t.setDaemon(true);
            return t;
        });
        emailScheduler.scheduleAtFixedRate(this::runBackgroundEmailSync, minutes, minutes, TimeUnit.MINUTES);
    }

    private synchronized void stopEmailScheduler() {
        if (emailScheduler != null) {
            emailScheduler.shutdownNow();
            emailScheduler = null;
        }
    }

    private void runBackgroundEmailSync() {
        if (!canManageDocs || imapSettings == null || !imapSettings.isConfigured()) {
            return;
        }
        try {
            List<EmailDocumentCollectorService.CollectedDocumentResult> imported =
                    emailCollectorService.collectUnreadDocuments(currentUser, imapSettings);
            if (!imported.isEmpty()) {
                Platform.runLater(() -> {
                    loadRepositoryData();
                    loadCandidateChecklistData();
                    showAnimatedToast("Automatski prijem dokumenta", imported.get(0).toToastMessage(), false);
                });
            }
        } catch (Exception ignored) {
        }
    }

    @FXML
    private void handleCheckIncomingEmails() {
        if (!canManageDocs) return;
        if (imapSettings == null || !imapSettings.isConfigured()) {
            openImapSettingsOverlay();
            showImapError("Unesite IMAP podatke za povezivanje sa e-mail sandučetom autoškole.");
            return;
        }

        if (checkEmailsButton != null) {
            checkEmailsButton.setDisable(true);
            checkEmailsButton.setText("Provjera u toku...");
        }

        Task<List<EmailDocumentCollectorService.CollectedDocumentResult>> task = new Task<>() {
            @Override
            protected List<EmailDocumentCollectorService.CollectedDocumentResult> call() throws Exception {
                return emailCollectorService.collectUnreadDocuments(currentUser, imapSettings);
            }
        };

        task.setOnSucceeded(ev -> {
            resetCheckEmailsButton();
            List<EmailDocumentCollectorService.CollectedDocumentResult> imported = task.getValue();
            if (imported == null || imported.isEmpty()) {
                showAnimatedToast("IMAP provjera završena", "Nema novih nepročitanih e-mailova sa dokumentima.", false);
            } else {
                loadRepositoryData();
                loadCandidateChecklistData();
                String message = imported.size() == 1
                        ? imported.get(0).toToastMessage()
                        : imported.get(0).toToastMessage() + " (ukupno pohranjeno: " + imported.size() + ")";
                showAnimatedToast("E-mail dokumentacija zaprimljena", message, false);
            }
        });

        task.setOnFailed(ev -> {
            resetCheckEmailsButton();
            Throwable ex = task.getException();
            String msg = ex != null && ex.getMessage() != null
                    ? ex.getMessage()
                    : "Neuspješno povezivanje na IMAP server.";
            showAnimatedToast("IMAP greška", msg, true);
        });

        Thread worker = new Thread(task, "drivedesk-imap-manual-check");
        worker.setDaemon(true);
        worker.start();
    }

    private void resetCheckEmailsButton() {
        if (checkEmailsButton != null) {
            checkEmailsButton.setDisable(false);
            checkEmailsButton.setText("Provjeri pristigle e-mailove");
        }
    }

    @FXML
    private void openImapSettingsOverlay() {
        if (!canManageDocs || imapSettingsView == null) return;
        if (imapSettings == null) {
            imapSettings = ImapSettings.load();
        }
        imapHostField.setText(imapSettings.getHost());
        imapPortField.setText(String.valueOf(imapSettings.getPort()));
        imapEmailField.setText(imapSettings.getEmail());
        imapPasswordField.setText(imapSettings.getAppPassword());
        imapSslCheckBox.setSelected(imapSettings.isUseSsl());
        imapAutoSyncCheckBox.setSelected(imapSettings.isAutoSyncEnabled());
        imapIntervalField.setText(String.valueOf(imapSettings.getIntervalMinutes()));
        hideImapError();
        showOverlayView(imapSettingsView);
    }

    @FXML
    private void saveImapSettings() {
        if (!applyAndPersistImapForm()) {
            return;
        }
        closeOverlay();
        showAnimatedToast("IMAP postavke sačuvane", "Kredencijali za prijem dokumenata su uspješno ažurirani.", false);
    }

    @FXML
    private void saveAndCheckImap() {
        if (!applyAndPersistImapForm()) {
            return;
        }
        closeOverlay();
        handleCheckIncomingEmails();
    }

    private boolean applyAndPersistImapForm() {
        if (!canManageDocs) return false;
        String host = imapHostField.getText() == null ? "" : imapHostField.getText().trim();
        String email = imapEmailField.getText() == null ? "" : imapEmailField.getText().trim();
        String pass = imapPasswordField.getText() == null ? "" : imapPasswordField.getText();
        int port;
        int interval;
        try {
            port = Integer.parseInt(imapPortField.getText().trim());
            if (port <= 0 || port > 65535) throw new NumberFormatException();
        } catch (Exception e) {
            showImapError("Unesite ispravan IMAP port (npr. 993).");
            return false;
        }
        try {
            interval = Integer.parseInt(imapIntervalField.getText().trim());
            if (interval < 1 || interval > 120) throw new NumberFormatException();
        } catch (Exception e) {
            showImapError("Interval provjere mora biti između 1 i 120 minuta.");
            return false;
        }
        if (host.isEmpty() || email.isEmpty() || pass.isEmpty()) {
            showImapError("Host, e-mail adresa i App Password su obavezni.");
            return false;
        }

        imapSettings.setHost(host);
        imapSettings.setPort(port);
        imapSettings.setEmail(email);
        imapSettings.setAppPassword(pass);
        imapSettings.setUseSsl(imapSslCheckBox.isSelected());
        imapSettings.setAutoSyncEnabled(imapAutoSyncCheckBox.isSelected());
        imapSettings.setIntervalMinutes(interval);

        try {
            imapSettings.save();
            if (imapSettings.isAutoSyncEnabled()) {
                startEmailScheduler();
            } else {
                stopEmailScheduler();
            }
            return true;
        } catch (IOException e) {
            showImapError("Greška pri spremanju postavki: " + e.getMessage());
            return false;
        }
    }

    // ==================== TOAST NOTIFIKACIJA ====================

    public void showAnimatedToast(String title, String message, boolean isError) {
        if (toastBanner == null) return;
        if (toastAutoHide != null) {
            toastAutoHide.stop();
        }
        toastTitleLabel.setText(title);
        toastMessageLabel.setText(message);
        toastBanner.getStyleClass().removeAll("toast-error", "toast-success");
        toastBanner.getStyleClass().add(isError ? "toast-error" : "toast-success");

        toastBanner.setManaged(true);
        toastBanner.setVisible(true);
        toastBanner.setOpacity(0);
        toastBanner.setTranslateY(-14);
        toastBanner.setScaleX(0.96);
        toastBanner.setScaleY(0.96);

        FadeTransition fade = new FadeTransition(Duration.millis(220), toastBanner);
        fade.setFromValue(0);
        fade.setToValue(1);

        TranslateTransition slide = new TranslateTransition(Duration.millis(260), toastBanner);
        slide.setFromY(-14);
        slide.setToY(0);
        slide.setInterpolator(SPRING_OUT);

        ScaleTransition scale = new ScaleTransition(Duration.millis(240), toastBanner);
        scale.setFromX(0.96);
        scale.setFromY(0.96);
        scale.setToX(1.0);
        scale.setToY(1.0);

        new ParallelTransition(fade, slide, scale).play();

        toastAutoHide = new PauseTransition(Duration.seconds(6));
        toastAutoHide.setOnFinished(e -> dismissToast());
        toastAutoHide.play();
    }

    @FXML
    private void dismissToast() {
        if (toastBanner == null || !toastBanner.isVisible()) return;
        if (toastAutoHide != null) {
            toastAutoHide.stop();
        }
        FadeTransition fade = new FadeTransition(Duration.millis(180), toastBanner);
        fade.setToValue(0);
        TranslateTransition slide = new TranslateTransition(Duration.millis(180), toastBanner);
        slide.setToY(-10);
        ParallelTransition out = new ParallelTransition(fade, slide);
        out.setOnFinished(e -> {
            toastBanner.setVisible(false);
            toastBanner.setManaged(false);
        });
        out.play();
    }

    // ==================== ADD / EDIT / DELETE (ADMIN & INSTRUCTOR) ====================

    @FXML
    private void openAddDocumentOverlay() {
        if (!canManageDocs) return;
        editingDocument = null;
        selectedUploadFile = null;
        formTitleLabel.setText("Dodaj dokument");
        formSubtitleLabel.setText("Odaberite PDF, Office ili slikovni dokument s računara i povežite ga s kandidatom.");
        saveDocButton.setText("Sačuvaj dokument");
        pickFileButton.setText("Odaberi datoteku s računara...");
        selectedFileLabel.setText("Nijedna datoteka nije odabrana (max 15 MB)");
        docTitleField.clear();
        docDescriptionArea.clear();
        docCategoryCombo.setValue(DocumentCategory.OBRASCI);
        docVisibilityCombo.setValue(DocumentVisibility.ALL_INSTRUCTORS);
        docCandidateCombo.setValue(null);
        hideFormError();
        showOverlayView(formView);
    }

    private void openEditDocumentOverlay(Document doc) {
        if (!canManageDocs) return;
        editingDocument = doc;
        selectedUploadFile = null;
        formTitleLabel.setText("Uredi dokument");
        formSubtitleLabel.setText("Ažurirajte naziv, kategoriju, vidljivost ili zamijenite priloženu datoteku.");
        saveDocButton.setText("Sačuvaj promjene");
        pickFileButton.setText("Zamijeni datoteku (opcionalno)...");
        selectedFileLabel.setText("Trenutno: " + doc.getFileName() + " (" + doc.getFormattedSize() + ")");
        docTitleField.setText(doc.getTitle());
        docDescriptionArea.setText(doc.getDescription() != null ? doc.getDescription() : "");
        docCategoryCombo.setValue(doc.getCategory());
        docVisibilityCombo.setValue(doc.getVisibility());
        if (doc.getCandidateId() != null) {
            docCandidateCombo.getItems().stream()
                    .filter(c -> c != null && c.getCandidateId() == doc.getCandidateId())
                    .findFirst()
                    .ifPresentOrElse(docCandidateCombo::setValue, () -> docCandidateCombo.setValue(null));
        } else {
            docCandidateCombo.setValue(null);
        }
        hideFormError();
        showOverlayView(formView);
    }

    @FXML
    private void pickFileFromComputer() {
        if (!canManageDocs) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Odaberite dokument s računara");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Podržani dokumenti",
                        "*.pdf", "*.doc", "*.docx", "*.xls", "*.xlsx", "*.png", "*.jpg", "*.jpeg", "*.txt"),
                new FileChooser.ExtensionFilter("PDF dokumenti (*.pdf)", "*.pdf"),
                new FileChooser.ExtensionFilter("Office dokumenti", "*.doc", "*.docx", "*.xls", "*.xlsx"),
                new FileChooser.ExtensionFilter("Slike", "*.png", "*.jpg", "*.jpeg")
        );
        File file = chooser.showOpenDialog(getWindow());
        if (file != null) {
            selectedUploadFile = file.toPath();
            selectedFileLabel.setText("Odabrano: " + file.getName() + " (" + formatSize(file.length()) + ")");
            if (docTitleField.getText() == null || docTitleField.getText().isBlank()) {
                String base = file.getName();
                int dot = base.lastIndexOf('.');
                docTitleField.setText(dot > 0 ? base.substring(0, dot).replace('_', ' ') : base);
            }
            hideFormError();
        }
    }

    @FXML
    private void saveDocument() {
        if (!canManageDocs) {
            showFormError("Nemate aktivan korisnički račun za pohranu dokumenata.");
            return;
        }
        String title = docTitleField.getText();
        String desc = docDescriptionArea.getText();
        DocumentCategory category = docCategoryCombo.getValue();
        DocumentVisibility visibility = docVisibilityCombo.getValue() != null
                ? docVisibilityCombo.getValue()
                : DocumentVisibility.ALL_INSTRUCTORS;
        Candidate candidate = docCandidateCombo.getValue();
        Integer candidateId = candidate != null ? candidate.getCandidateId() : null;

        try {
            if (editingDocument == null) {
                if (selectedUploadFile == null) {
                    showFormError("Odaberite datoteku s računara.");
                    return;
                }
                documentService.addDocument(currentUser, title, desc, category, visibility, candidateId, selectedUploadFile);
                syncUploadedCandidateDocument(candidateId, title);
                showAnimatedToast("Dokument dodan", "Dokument \"" + title + "\" je uspješno pohranjen.", false);
            } else {
                documentService.updateDocument(currentUser, editingDocument, title, desc, category, visibility, candidateId, selectedUploadFile);
                if (selectedUploadFile != null) syncUploadedCandidateDocument(candidateId, title);
                showAnimatedToast("Dokument ažuriran", "Izmjene na dokumentu \"" + title + "\" su sačuvane.", false);
            }
            closeOverlay();
            loadRepositoryData();
            loadCandidateChecklistData();
        } catch (IllegalArgumentException | SecurityException | IOException | DAOException ex) {
            showFormError(ex.getMessage() != null ? ex.getMessage() : "Greška prilikom spremanja dokumenta.");
        }
    }

    private void syncUploadedCandidateDocument(Integer candidateId, String title) {
        if (candidateId == null) return;
        CandidateDocumentSummary summary = candidateSummaries.stream()
                .filter(candidate -> candidate.getCandidateId() == candidateId)
                .findFirst().orElse(null);
        if (summary == null) return;
        String normalizedTitle = normalizeDocumentName(title);
        summary.getItems().stream()
                .filter(item -> normalizedTitle.contains(normalizeDocumentName(item.getDocumentName()))
                        || normalizeDocumentName(item.getDocumentName()).contains(normalizedTitle))
                .findFirst().ifPresent(item -> {
                    item.setSubmitted(true);
                    item.setSubmissionDate(LocalDate.now());
                });
        documentService.saveCandidateDocumentStates(currentUser, candidateId, summary.getItems(), summary.getNote());
    }

    private String normalizeDocumentName(String value) {
        if (value == null) return "";
        String plain = Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return plain.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "");
    }

    private void openDeleteConfirmOverlay(Document doc) {
        if (!canManageDocs) return;
        pendingDeleteDocument = doc;
        deleteDocSummaryLabel.setText("Dokument \"" + doc.getTitle() + "\" (" + doc.getFileName() + ") bit će trajno uklonjen.");
        showOverlayView(deleteView);
    }

    @FXML
    private void confirmDeleteDocument() {
        if (!canManageDocs || pendingDeleteDocument == null) return;
        String deletedTitle = pendingDeleteDocument.getTitle();
        try {
            documentService.deleteDocument(currentUser, pendingDeleteDocument.getDocumentId());
            pendingDeleteDocument = null;
            closeOverlay();
            loadRepositoryData();
            showAnimatedToast("Dokument uklonjen", "Dokument \"" + deletedTitle + "\" je trajno obrisan.", false);
        } catch (SecurityException | DAOException ex) {
            closeOverlay();
            showAnimatedToast("Brisanje nije uspjelo", ex.getMessage() != null ? ex.getMessage() : "Greška pri brisanju.", true);
        }
    }

    // ==================== OPEN & DOWNLOAD (ADMIN & INSTRUCTOR) ====================

    private void openPreviewOverlay(Document doc) {
        previewingDocument = doc;
        previewTitleLabel.setText(doc.getTitle());
        previewMetaLabel.setText(doc.getFileName() + " • " + doc.getFormattedSize()
                + (doc.getUploadedAt() != null ? " • Dodano " + doc.getUploadedAt().format(DATE_FORMAT) : ""));
        previewCategoryBadge.setText(doc.getCategory() != null ? doc.getCategory().getDisplayName() : "Dokument");
        previewVisibilityBadge.setText(doc.getVisibility() != null ? doc.getVisibility().getBadgeLabel() : "");
        previewDescriptionLabel.setText(doc.getDescription() != null && !doc.getDescription().isBlank()
                ? doc.getDescription()
                : "Nema dodatnog opisa dokumenta.");

        previewImageView.setVisible(false);
        previewImageView.setManaged(false);
        previewTextArea.setVisible(false);
        previewTextArea.setManaged(false);
        previewExternalHintBox.setVisible(false);
        previewExternalHintBox.setManaged(false);

        String ext = doc.getFileExtension() == null ? "" : doc.getFileExtension().toLowerCase(Locale.ROOT);
        try {
            byte[] bytes = documentService.loadReadableBytes(currentUser, doc);
            if (List.of("png", "jpg", "jpeg").contains(ext)) {
                previewImageView.setImage(new Image(new ByteArrayInputStream(bytes)));
                previewImageView.setVisible(true);
                previewImageView.setManaged(true);
            } else if ("pdf".equals(ext)) {
                byte[] renderedPng = PdfDocumentGenerator.renderFirstPagePng(bytes);
                if (renderedPng.length > 0) {
                    previewImageView.setImage(new Image(new ByteArrayInputStream(renderedPng)));
                    previewImageView.setVisible(true);
                    previewImageView.setManaged(true);
                } else {
                    previewExternalHintBox.setVisible(true);
                    previewExternalHintBox.setManaged(true);
                }
            } else if ("txt".equals(ext)) {
                previewTextArea.setText(new String(bytes, StandardCharsets.UTF_8));
                previewTextArea.setVisible(true);
                previewTextArea.setManaged(true);
            } else {
                previewExternalHintBox.setVisible(true);
                previewExternalHintBox.setManaged(true);
            }
        } catch (Exception ex) {
            previewExternalHintBox.setVisible(true);
            previewExternalHintBox.setManaged(true);
        }

        showOverlayView(previewView);
    }

    @FXML
    private void handleOpenExternalFromPreview() {
        if (previewingDocument == null) return;
        try {
            Path tempFile = documentService.prepareTempFileForOpen(currentUser, previewingDocument);
            HelloApplication.openExternalFile(tempFile);
        } catch (Exception ignored) {
        }
    }

    @FXML
    private void handleDownloadFromPreview() {
        if (previewingDocument != null) {
            handleDownloadDocument(previewingDocument);
        }
    }

    private void handleDownloadDocument(Document doc) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Preuzmi dokument");
        chooser.setInitialFileName(doc.getFileName());
        File target = chooser.showSaveDialog(getWindow());
        if (target != null) {
            try {
                documentService.exportToDestination(currentUser, doc, target.toPath());
                showAnimatedToast("Preuzimanje završeno", "Datoteka je sačuvana: " + target.getName(), false);
            } catch (Exception ignored) {
            }
        }
    }

    @FXML
    private void handleExportCsv() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Izvoz spiska dokumenata u CSV");
        chooser.setInitialFileName("drivedesk_dokumenti.csv");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV datoteke (*.csv)", "*.csv"));
        File target = chooser.showSaveDialog(getWindow());
        if (target != null) {
            try {
                documentService.exportRepositoryCsv(filteredDocs, target.toPath());
                showAnimatedToast("Izvoz u CSV završen", "Sačuvano " + filteredDocs.size() + " zapisa u " + target.getName(), false);
            } catch (IOException ignored) {
            }
        }
    }

    // ==================== CANDIDATE DOCUMENT CHECKLIST TAB ====================

    private void loadCandidateChecklistData() {
        try {
            candidateSummaries = documentService.findCandidateDocumentsForUser(currentUser, currentInstructorId);
        } catch (DAOException e) {
            candidateSummaries = List.of();
        }
        updateCandidateStats();
        renderCandidatesList();
        if (!candidateSummaries.isEmpty()) {
            selectCandidateSummary(candidateSummaries.get(0));
        } else {
            clearSelectedCandidateDetails();
        }
    }

    private void updateCandidateStats() {
        int total = candidateSummaries.size();
        int complete = (int) candidateSummaries.stream().filter(CandidateDocumentSummary::isComplete).count();
        int incomplete = total - complete;
        int missingDocs = candidateSummaries.stream().mapToInt(CandidateDocumentSummary::getMissingCount).sum();

        if (totalLabel != null) totalLabel.setText(String.valueOf(total));
        if (completeLabel != null) completeLabel.setText(String.valueOf(complete));
        if (incompleteLabel != null) incompleteLabel.setText(String.valueOf(incomplete));
        if (missingLabel != null) missingLabel.setText(String.valueOf(missingDocs));
    }

    private void renderCandidatesList() {
        if (candidatesList == null) return;
        String query = searchField != null && searchField.getText() != null
                ? searchField.getText().trim().toLowerCase(BS_LOCALE)
                : "";
        String filter = activeCandidateFilter != null && !activeCandidateFilter.isBlank()
                ? activeCandidateFilter
                : (statusFilter != null ? statusFilter.getValue() : "Svi");

        List<CandidateDocumentSummary> filtered = candidateSummaries.stream()
                .filter(c -> query.isEmpty()
                        || c.getFullName().toLowerCase(BS_LOCALE).contains(query)
                        || (c.getJmbg() != null && c.getJmbg().contains(query)))
                .filter(c -> {
                    if ("Kompletna".equals(filter) || "Kompletno".equals(filter)) return c.isComplete();
                    if ("Nepotpuna".equals(filter) || "Nepotpuno".equals(filter) || "Nedostaje".equals(filter)) return !c.isComplete();
                    if ("Fali ljekarsko".equals(filter)) {
                        return c.getItems().stream().anyMatch(it ->
                                it.getDocumentName() != null
                                        && it.getDocumentName().toLowerCase(BS_LOCALE).contains("ljekarsko")
                                        && !it.isSubmitted());
                    }
                    return true;
                })
                .toList();

        candidatesList.getChildren().clear();
        if (filtered.isEmpty()) {
            Label empty = new Label("Nema kandidata za odabrani filter.");
            empty.getStyleClass().add("table-empty-description");
            candidatesList.getChildren().add(empty);
        } else {
            int idx = 0;
            for (CandidateDocumentSummary summary : filtered) {
                HBox item = new HBox(10);
                item.setAlignment(Pos.CENTER_LEFT);
                item.getStyleClass().add("candidate-item");
                if (selectedCandidateSummary != null
                        && selectedCandidateSummary.getCandidateId() == summary.getCandidateId()) {
                    item.getStyleClass().add("candidate-selected");
                }

                StackPane avatar = new StackPane(new Label(summary.getInitials()));
                avatar.getStyleClass().addAll("avatar-circle", "avatar-tone-" + (Math.abs(summary.getCandidateId()) % 5));
                avatar.getChildren().get(0).getStyleClass().add("avatar-text");

                Label name = new Label(summary.getFullName());
                name.getStyleClass().add("cell-name");
                Label jmbg = new Label(summary.getJmbg() != null ? summary.getJmbg() : "");
                jmbg.getStyleClass().add("cell-muted");
                ProgressBar candidateProgress = new ProgressBar(summary.getTotalCount() > 0
                        ? (double) summary.getSubmittedCount() / summary.getTotalCount() : 0);
                candidateProgress.setPrefWidth(135);
                candidateProgress.setPrefHeight(5);
                candidateProgress.getStyleClass().add("candidate-progress");
                updateDocumentProgressStyle(candidateProgress, summary.isComplete());
                VBox textBox = new VBox(3, name, jmbg, candidateProgress);
                HBox.setHgrow(textBox, Priority.ALWAYS);

                Label countPill = new Label(summary.isComplete() ? "OK" : "Fali");
                countPill.getStyleClass().addAll("pill", summary.isComplete() ? "pill-green" : "pill-orange");

                item.getChildren().addAll(avatar, textBox, countPill);
                item.setOnMouseClicked(e -> {
                    selectCandidateSummary(summary);
                    renderCandidatesList();
                });
                attachCardHover(item, 1.01, -2);
                candidatesList.getChildren().add(item);
                animateFadeSlideIn(item, Math.min(idx++, 10) * 28L);
            }
        }
        listCountLabel.setText("Prikazano " + filtered.size() + " od " + candidateSummaries.size() + " kandidata");
    }

    private void selectCandidateSummary(CandidateDocumentSummary summary) {
        selectedCandidateSummary = summary;
        candidateAvatarLabel.setText(summary.getInitials());
        candidateNameLabel.setText(summary.getFullName());
        String candidatePhone = allCandidates.stream()
                .filter(candidate -> candidate.getCandidateId() == summary.getCandidateId())
                .map(Candidate::getPhone)
                .filter(phone -> phone != null && !phone.isBlank())
                .findFirst().orElse("—");
        String categorySummary = "Nije unesena";
        try {
            List<String> categories = candidateDAO.findAllCandidateCategories().stream().filter(c -> c.candidateId() == summary.getCandidateId()).map(c -> c.categoryCode()).filter(code -> code != null && !code.isBlank()).distinct().toList();
            if (!categories.isEmpty()) categorySummary = String.join(", ", categories);
        } catch (RuntimeException ignored) {
            // Keep the dossier available if the optional category lookup fails.
        }
        candidateInfoLabel.setText("JMBG: " + (summary.getJmbg() != null ? summary.getJmbg() : "—")
                + "   ·   Kategorija: " + categorySummary + "   ·   Telefon: " + candidatePhone);

        int submitted = summary.getSubmittedCount();
        int total = summary.getTotalCount();
        docCountLabel.setText(submitted + " / " + total + " dokumenata");
        docCountLabel.getStyleClass().removeAll("pill-gray", "pill-green", "pill-orange");
        docCountLabel.getStyleClass().add(summary.isComplete() ? "pill-green" : "pill-orange");
        docProgress.setProgress(total > 0 ? (double) submitted / total : 0.0);
        updateDocumentProgressStyle(docProgress, summary.isComplete());

        checklistContainer.getChildren().clear();
        int idx = 0;
        for (CandidateDocumentItem item : summary.getItems()) {
            CheckBox checkBox = new CheckBox();
            checkBox.setSelected(item.isSubmitted());
            checkBox.setDisable(!canManageDocs);

            Label docTitle = new Label(item.getDocumentName());
            docTitle.getStyleClass().add("cell-name");
            Label dateLabel = new Label(item.isSubmitted() && item.getSubmissionDate() != null
                    ? "Predano: " + item.getSubmissionDate().format(DATE_FORMAT)
                    : "Potreban dokument kandidata");
            dateLabel.getStyleClass().add("cell-muted");
            VBox meta = new VBox(1, docTitle, dateLabel);

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            Document attachedDocument = findCandidateDocument(summary.getCandidateId(), item.getDocumentName());
            StackPane statusIcon = new StackPane();
            statusIcon.getStyleClass().add("doc-status-icon");
            Label statusGlyph = new Label();
            statusGlyph.getStyleClass().add("doc-status-glyph");
            statusIcon.getChildren().add(statusGlyph);
            Label badge = new Label();
            badge.getStyleClass().add("pill");
            updateChecklistStatus(statusIcon, statusGlyph, badge, dateLabel, item, attachedDocument != null);

            Button previewButton = new Button("Pregled");
            previewButton.getStyleClass().add("doc-action-btn");
            previewButton.setDisable(attachedDocument == null);
            previewButton.setOnAction(event -> {
                Document latest = findCandidateDocument(summary.getCandidateId(), item.getDocumentName());
                if (latest != null) openPreviewOverlay(latest);
            });
            Button markSubmittedButton = new Button(item.isSubmitted() ? "Predato" : "+ Označi predato");
            markSubmittedButton.getStyleClass().addAll("doc-action-btn",
                    item.isSubmitted() ? "doc-action-submitted" : "doc-action-submit");
            markSubmittedButton.setDisable(!canManageDocs);
            markSubmittedButton.setOnAction(event -> {
                if (!canManageDocs) return;
                checkBox.setSelected(!checkBox.isSelected());
                boolean submittedNow = checkBox.isSelected();
                markSubmittedButton.setText(submittedNow ? "Predato" : "+ Označi predato");
                markSubmittedButton.getStyleClass().removeAll("doc-action-submitted", "doc-action-submit");
                markSubmittedButton.getStyleClass().add(submittedNow ? "doc-action-submitted" : "doc-action-submit");
            });

            Button uploadButton = new Button(attachedDocument == null ? "+ Dodaj fajl" : "Zamijeni");
            uploadButton.getStyleClass().add("doc-action-btn");
            uploadButton.setVisible(canManageDocs);
            uploadButton.setManaged(canManageDocs);
            uploadButton.setOnAction(event -> {
                Document latest = findCandidateDocument(summary.getCandidateId(), item.getDocumentName());
                if (latest != null) {
                    openEditDocumentOverlay(latest);
                } else {
                    openAddDocumentOverlay();
                    docTitleField.setText(item.getDocumentName());
                    docCategoryCombo.setValue(categoryForChecklistItem(item.getDocumentName()));
                    docCandidateCombo.getItems().stream()
                            .filter(candidate -> candidate.getCandidateId() == summary.getCandidateId())
                            .findFirst().ifPresent(docCandidateCombo::setValue);
                }
            });

            boolean[] changing = {false};
            checkBox.selectedProperty().addListener((obs, oldVal, newVal) -> {
                if (changing[0]) return;
                if (!canManageDocs) return;
                LocalDate previousDate = item.getSubmissionDate();
                item.setSubmitted(newVal);
                item.setSubmissionDate(newVal ? LocalDate.now() : null);
                updateChecklistStatus(statusIcon, statusGlyph, badge, dateLabel, item, attachedDocument != null);
                markSubmittedButton.setText(newVal ? "Predato" : "+ Označi predato");
                markSubmittedButton.getStyleClass().removeAll("doc-action-submitted", "doc-action-submit");
                markSubmittedButton.getStyleClass().add(newVal ? "doc-action-submitted" : "doc-action-submit");
                int subNow = summary.getSubmittedCount();
                docCountLabel.setText(subNow + " / " + summary.getTotalCount() + " dokumenata");
                boolean completeNow = summary.isComplete();
                docCountLabel.getStyleClass().removeAll("pill-gray", "pill-green", "pill-orange");
                docCountLabel.getStyleClass().add(completeNow ? "pill-green" : "pill-orange");
                updateDocumentProgressStyle(docProgress, completeNow);
                double targetProgress = summary.getTotalCount() > 0 ? (double) subNow / summary.getTotalCount() : 0.0;
                Timeline progressAnimation = new Timeline(new KeyFrame(Duration.millis(260),
                        new KeyValue(docProgress.progressProperty(), targetProgress, Interpolator.EASE_OUT)));
                progressAnimation.play();
                try {
                    documentService.saveCandidateDocumentStates(currentUser, summary.getCandidateId(), summary.getItems(), noteField.getText());
                    renderCandidatesList();
                } catch (RuntimeException ex) {
                    changing[0] = true;
                    item.setSubmitted(oldVal);
                    item.setSubmissionDate(previousDate);
                    checkBox.setSelected(oldVal);
                    updateChecklistStatus(statusIcon, statusGlyph, badge, dateLabel, item, attachedDocument != null);
                    markSubmittedButton.setText(oldVal ? "Predato" : "+ Označi predato");
                    markSubmittedButton.getStyleClass().removeAll("doc-action-submitted", "doc-action-submit");
                    markSubmittedButton.getStyleClass().add(oldVal ? "doc-action-submitted" : "doc-action-submit");
                    int restored = summary.getSubmittedCount();
                    docCountLabel.setText(restored + " / " + summary.getTotalCount() + " dokumenata");
                    docProgress.setProgress(summary.getTotalCount() > 0 ? (double) restored / summary.getTotalCount() : 0.0);
                    boolean restoredComplete = summary.isComplete();
                    docCountLabel.getStyleClass().removeAll("pill-gray", "pill-green", "pill-orange");
                    docCountLabel.getStyleClass().add(restoredComplete ? "pill-green" : "pill-orange");
                    updateDocumentProgressStyle(docProgress, restoredComplete);
                    changing[0] = false;
                    showAnimatedToast("Status nije sačuvan", ex.getMessage() == null ? "Provjerite vezu s bazom." : ex.getMessage(), true);
                }
            });

            HBox actions = new HBox(6, previewButton, markSubmittedButton, uploadButton);
            actions.setAlignment(Pos.CENTER_RIGHT);
            HBox row = new HBox(10, statusIcon, checkBox, meta, spacer, badge, actions);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("doc-row");
            attachCardHover(row, 1.006, -1);
            checklistContainer.getChildren().add(row);
            animateFadeSlideIn(row, idx++ * 35L);
        }

        noteField.setText(summary.getNote() != null ? summary.getNote() : "");
        noteField.setDisable(!canManageDocs);
        if (saveButton != null) saveButton.setDisable(!canManageDocs);
        if (cancelButton != null) cancelButton.setDisable(!canManageDocs);
    }

    private Document findCandidateDocument(int candidateId, String title) {
        String expected = normalizeDocumentName(title);
        return allAccessibleDocs.stream()
                .filter(document -> document.getCandidateId() != null && document.getCandidateId() == candidateId)
                .filter(document -> {
                    String actual = normalizeDocumentName(document.getTitle());
                    return actual.equals(expected) || actual.contains(expected) || expected.contains(actual);
                })
                .findFirst().orElse(null);
    }

    private DocumentCategory categoryForChecklistItem(String title) {
        String normalized = normalizeDocumentName(title);
        if (normalized.contains("ljekarsko")) return DocumentCategory.LJEKARSKO_UVJERENJE;
        if (normalized.contains("licna") || normalized.contains("cips")) return DocumentCategory.LICNI_DOKUMENTI;
        return DocumentCategory.DOKUMENTACIJA_KANDIDATA;
    }

    private void updateDocumentProgressStyle(ProgressBar progressBar, boolean complete) {
        progressBar.getStyleClass().removeAll("documents-progress-complete", "documents-progress-incomplete");
        progressBar.getStyleClass().add(complete ? "documents-progress-complete" : "documents-progress-incomplete");
    }

    private void clearSelectedCandidateDetails() {
        selectedCandidateSummary = null;
        candidateAvatarLabel.setText("?");
        candidateNameLabel.setText("Nije odabran kandidat");
        candidateInfoLabel.setText("Odaberite kandidata sa liste da vidite dokumentaciju.");
        docCountLabel.setText("0 / 0 dokumenata");
        docCountLabel.getStyleClass().removeAll("pill-green", "pill-orange");
        if (!docCountLabel.getStyleClass().contains("pill-gray")) docCountLabel.getStyleClass().add("pill-gray");
        docProgress.setProgress(0);
        updateDocumentProgressStyle(docProgress, false);
        checklistContainer.getChildren().clear();
        noteField.clear();
        noteField.setDisable(true);
    }

    @FXML
    private void handleSaveCandidateChecklist() {
        if (!canManageDocs || selectedCandidateSummary == null) return;
        try {
            documentService.saveCandidateDocumentStates(
                    currentUser,
                    selectedCandidateSummary.getCandidateId(),
                    selectedCandidateSummary.getItems(),
                    noteField.getText()
            );
            int selectedId = selectedCandidateSummary.getCandidateId();
            String savedName = selectedCandidateSummary.getFullName();
            loadCandidateChecklistData();
            candidateSummaries.stream()
                    .filter(c -> c.getCandidateId() == selectedId)
                    .findFirst()
                    .ifPresent(this::selectCandidateSummary);
            showAnimatedToast("Evidencija sačuvana", "Status dokumentacije za kandidata " + savedName + " je ažuriran.", false);
        } catch (SecurityException | DAOException ex) {
            showAnimatedToast("Greška pri spremanju", ex.getMessage() != null ? ex.getMessage() : "Pokušajte ponovo.", true);
        }
    }

    private void updateChecklistStatus(StackPane icon, Label glyph, Label badge, Label dateLabel,
                                       CandidateDocumentItem item, boolean fileAttached) {
        String iconClass;
        String badgeClass;
        if (item.isSubmitted()) {
            iconClass = "doc-status-success";
            badgeClass = "pill-green";
            glyph.setText("✓");
            badge.setText("Dostavljeno");
            dateLabel.setText(item.getSubmissionDate() != null
                    ? "Predano: " + item.getSubmissionDate().format(DATE_FORMAT)
                    : "Dokumentacija evidentirana");
        } else if (fileAttached) {
            iconClass = "doc-status-warning";
            badgeClass = "pill-orange";
            glyph.setText("!");
            badge.setText("Za provjeru");
            dateLabel.setText("Fajl je učitan i čeka evidenciju");
        } else {
            iconClass = "doc-status-warning";
            badgeClass = "pill-orange";
            glyph.setText("!");
            badge.setText("Nedostaje");
            dateLabel.setText("Nije predano");
        }
        icon.getStyleClass().removeAll("doc-status-success", "doc-status-warning", "doc-status-missing");
        icon.getStyleClass().add(iconClass);
        badge.getStyleClass().removeAll("pill-green", "pill-orange", "pill-red", "pill-gray");
        badge.getStyleClass().add(badgeClass);
    }

    @FXML
    private void handleCancelCandidateChecklist() {
        if (selectedCandidateSummary != null) {
            int selectedId = selectedCandidateSummary.getCandidateId();
            loadCandidateChecklistData();
            candidateSummaries.stream()
                    .filter(c -> c.getCandidateId() == selectedId)
                    .findFirst()
                    .ifPresent(this::selectCandidateSummary);
        }
    }

    // ==================== OVERLAY HELPERS ====================

    private void showOverlayView(Node targetSubview) {
        formView.setVisible(targetSubview == formView);
        formView.setManaged(targetSubview == formView);
        previewView.setVisible(targetSubview == previewView);
        previewView.setManaged(targetSubview == previewView);
        deleteView.setVisible(targetSubview == deleteView);
        deleteView.setManaged(targetSubview == deleteView);
        if (imapSettingsView != null) {
            imapSettingsView.setVisible(targetSubview == imapSettingsView);
            imapSettingsView.setManaged(targetSubview == imapSettingsView);
        }

        documentOverlay.setManaged(true);
        documentOverlay.setOpacity(0);
        documentOverlay.setVisible(true);
        drawerCard.setTranslateX(32);

        FadeTransition fade = new FadeTransition(Duration.millis(180), documentOverlay);
        fade.setFromValue(0);
        fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.millis(230), drawerCard);
        slide.setFromX(32);
        slide.setToX(0);
        slide.setInterpolator(SPRING_OUT);
        new ParallelTransition(fade, slide).play();
    }

    @FXML
    private void closeOverlay() {
        if (documentOverlay == null || !documentOverlay.isVisible()) return;
        FadeTransition fade = new FadeTransition(Duration.millis(150), documentOverlay);
        fade.setToValue(0);
        TranslateTransition slide = new TranslateTransition(Duration.millis(170), drawerCard);
        slide.setToX(32);
        ParallelTransition close = new ParallelTransition(fade, slide);
        close.setOnFinished(e -> {
            documentOverlay.setVisible(false);
            documentOverlay.setManaged(false);
            drawerCard.setTranslateX(0);
        });
        close.play();
    }

    private void showFormError(String msg) {
        formErrorLabel.setText(msg);
        formErrorLabel.setVisible(true);
        formErrorLabel.setManaged(true);
    }

    private void hideFormError() {
        formErrorLabel.setText("");
        formErrorLabel.setVisible(false);
        formErrorLabel.setManaged(false);
    }

    private void showImapError(String msg) {
        if (imapErrorLabel == null) return;
        imapErrorLabel.setText(msg);
        imapErrorLabel.setVisible(true);
        imapErrorLabel.setManaged(true);
    }

    private void hideImapError() {
        if (imapErrorLabel == null) return;
        imapErrorLabel.setText("");
        imapErrorLabel.setVisible(false);
        imapErrorLabel.setManaged(false);
    }

    private Window getWindow() {
        return pageContent != null && pageContent.getScene() != null
                ? pageContent.getScene().getWindow()
                : null;
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb);
        return String.format(Locale.US, "%.2f MB", kb / 1024.0);
    }
}
