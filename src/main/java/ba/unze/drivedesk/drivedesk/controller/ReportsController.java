package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.dao.CandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.LessonDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLLessonDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLPaymentDAO;
import ba.unze.drivedesk.drivedesk.dao.PaymentDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Exam;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.Payment;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.service.ExamService;
import ba.unze.drivedesk.drivedesk.service.ReportsService;
import ba.unze.drivedesk.drivedesk.service.ReportsService.KpiMetric;
import ba.unze.drivedesk.drivedesk.service.ReportsService.ReportPeriod;
import ba.unze.drivedesk.drivedesk.service.ReportsService.ReportSnapshot;
import ba.unze.drivedesk.drivedesk.service.ReportsService.ReportTab;
import ba.unze.drivedesk.drivedesk.service.ReportsService.ReportTableRow;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import javafx.beans.property.SimpleStringProperty;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.print.PrinterJob;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class ReportsController {

    private record InstructorOption(Integer instructorId, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private final ReportsService reportsService = new ReportsService();
    private final CandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();
    private final LessonDAO lessonDAO = new MySQLLessonDAO();
    private final PaymentDAO paymentDAO = new MySQLPaymentDAO();
    private final ExamService examService = new ExamService();

    private User currentUser;
    private boolean isAdmin;
    private Integer lockedInstructorId;
    private String currentOperatorName = "DriveDesk";

    private ReportTab activeTab = ReportTab.FINANCE;
    private ReportSnapshot currentSnapshot;

    @FXML private VBox reportRoot;

    private List<Candidate> allCandidates = List.of();
    private List<Instructor> allInstructors = List.of();
    private List<Lesson> allLessons = List.of();
    private List<Payment> allPayments = List.of();
    private List<Exam> allExams = List.of();

    @FXML private Label heroTitleLabel;
    @FXML private Label heroScopeBadge;
    @FXML private Label heroSubtitleLabel;
    @FXML private Button exportCsvBtn;
    @FXML private Button exportPdfBtn;
    @FXML private Label statusBannerLabel;

    @FXML private Label kpi1TitleLabel;
    @FXML private Label kpi1ValueLabel;
    @FXML private Label kpi1NoteLabel;
    @FXML private Label kpi2TitleLabel;
    @FXML private Label kpi2ValueLabel;
    @FXML private Label kpi2NoteLabel;
    @FXML private Label kpi3TitleLabel;
    @FXML private Label kpi3ValueLabel;
    @FXML private Label kpi3NoteLabel;
    @FXML private Label kpi4TitleLabel;
    @FXML private Label kpi4ValueLabel;
    @FXML private Label kpi4NoteLabel;

    @FXML private Button tabFinanceBtn;
    @FXML private Button tabCandidatesBtn;
    @FXML private Button tabInstructorsBtn;
    @FXML private Button tabWorkloadBtn;
    @FXML private Button tabExamsBtn;

    @FXML private ComboBox<ReportPeriod> periodComboBox;
    @FXML private VBox instructorFilterBox;
    @FXML private ComboBox<InstructorOption> instructorComboBox;
    @FXML private TextField searchField;

    @FXML private TableView<ReportTableRow> reportTable;
    @FXML private TableColumn<ReportTableRow, String> col1;
    @FXML private TableColumn<ReportTableRow, String> col2;
    @FXML private TableColumn<ReportTableRow, String> col3;
    @FXML private TableColumn<ReportTableRow, String> col4;
    @FXML private TableColumn<ReportTableRow, String> col5;
    @FXML private TableColumn<ReportTableRow, String> col6;

    @FXML private Label footerSummaryLabel;
    @FXML private Label reportMetaLabel;

    @FXML
    private void initialize() {
        currentUser = UserSession.getCurrentUser();
        isAdmin = currentUser != null && currentUser.isActive() && "ADMIN".equalsIgnoreCase(currentUser.getRoleName());
        if (tabInstructorsBtn != null) {
            tabInstructorsBtn.setVisible(isAdmin);
            tabInstructorsBtn.setManaged(isAdmin);
        }
        if (currentUser != null && currentUser.getUsername() != null && !currentUser.getUsername().isBlank()) {
            currentOperatorName = currentUser.getUsername();
        }

        configureTableColumns();
        configureCardHoverEffects();
        configureFilters();
        reloadDataFromDatabase();
    }

    private void configureTableColumns() {
        col1.setCellValueFactory(data -> new SimpleStringProperty(safe(data.getValue().col1())));
        col2.setCellValueFactory(data -> new SimpleStringProperty(safe(data.getValue().col2())));
        col3.setCellValueFactory(data -> new SimpleStringProperty(safe(data.getValue().col3())));
        col4.setCellValueFactory(data -> new SimpleStringProperty(safe(data.getValue().col4())));
        col5.setCellValueFactory(data -> new SimpleStringProperty(safe(data.getValue().col5())));
        col6.setCellValueFactory(data -> new SimpleStringProperty(safe(data.getValue().col6())));
        col1.setCellFactory(column -> createReportCell());
        col2.setCellFactory(column -> createReportCell());
        col3.setCellFactory(column -> createReportCell());
        col4.setCellFactory(column -> createReportCell());
        col5.setCellFactory(column -> createReportCell());
        col6.setCellFactory(column -> createReportCell());
    }

    private TableCell<ReportTableRow, String> createReportCell() {
        return new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("rep-status-cell", "rep-amount-cell");
                if (empty || item == null || item.isBlank()) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                String value = item.trim();
                String statusClass = statusClass(value);
                String activityClass = activityClass(value);
                if (statusClass != null) {
                    Label badge = new Label(value);
                    badge.getStyleClass().addAll("rep-status-badge", statusClass);
                    setText(null);
                    setGraphic(badge);
                    getStyleClass().add("rep-status-cell");
                } else if (activityClass != null) {
                    Label badge = new Label(value);
                    badge.getStyleClass().addAll("rep-type-badge", activityClass);
                    setText(null);
                    setGraphic(badge);
                    getStyleClass().add("rep-status-cell");
                } else {
                    setGraphic(null);
                    setText(value);
                    if (value.toUpperCase(Locale.ROOT).contains("KM")) {
                        getStyleClass().add("rep-amount-cell");
                    }
                }
            }
        };
    }

    private String statusClass(String value) {
        String normalized = value.toLowerCase(Locale.ROOT);
        if (normalized.startsWith("dug:") || normalized.startsWith("nije položio")
                || normalized.startsWith("pao") || normalized.equals("otkazan")
                || normalized.equals("neaktivan")) {
            return "rep-status-overdue";
        }
        if (normalized.equals("isplaćeno") || normalized.startsWith("položio")
                || normalized.startsWith("položila") || normalized.equals("održan")
                || normalized.equals("završen") || normalized.equals("aktivan")) {
            return "rep-status-paid";
        }
        if (normalized.startsWith("preostalo") || normalized.contains("djelimično")
                || normalized.contains("u toku") || normalized.startsWith("zakazan")
                || normalized.startsWith("na čekanju") || normalized.equals("odgođen")) {
            return "rep-status-progress";
        }
        return null;
    }

    private String activityClass(String value) {
        String normalized = value.toLowerCase(Locale.ROOT);
        if (normalized.equals("vožnja") || normalized.contains("praktični")) return "rep-type-blue";
        if (normalized.equals("teorija") || normalized.contains("teorijski")) return "rep-type-purple";
        if (normalized.equals("motoristika") || normalized.equals("prva pomoć")) return "rep-type-teal";
        return null;
    }

    private void configureCardHoverEffects() {
        if (reportRoot == null) return;
        for (Node card : reportRoot.lookupAll(".rep-hero, .rep-kpi-card, .rep-panel")) {
            if (!card.getStyleClass().contains("rep-hover-card")) {
                card.getStyleClass().add("rep-hover-card");
            }
            double hoverScale = card.getStyleClass().contains("rep-panel") ? 1.006 : 1.018;
            card.setOnMouseEntered(event -> animateCard(card, hoverScale, -2));
            card.setOnMouseExited(event -> animateCard(card, 1.0, 0));
        }
        for (Node node : reportRoot.lookupAll(".rep-btn-pdf, .rep-btn-csv, .rep-btn-office, .rep-btn-print, .rep-btn-refresh, .rep-tab")) {
            if (node instanceof Button button) {
                button.setOnMouseEntered(event -> animateCard(button, 1.03, 0));
                button.setOnMouseExited(event -> animateCard(button, 1.0, 0));
                button.setOnMousePressed(event -> animateCard(button, 0.96, 0));
                button.setOnMouseReleased(event -> animateCard(button, button.isHover() ? 1.03 : 1.0, 0));
            }
        }
    }

    private void animateCard(Node card, double scale, double lift) {
        ScaleTransition grow = new ScaleTransition(Duration.millis(160), card);
        grow.setToX(scale);
        grow.setToY(scale);
        grow.setInterpolator(Interpolator.EASE_OUT);
        TranslateTransition rise = new TranslateTransition(Duration.millis(160), card);
        rise.setToY(lift);
        rise.setInterpolator(Interpolator.EASE_OUT);
        new ParallelTransition(grow, rise).play();
    }

    private void configureFilters() {
        if (periodComboBox != null) {
            periodComboBox.setItems(FXCollections.observableArrayList(ReportPeriod.values()));
            periodComboBox.setValue(ReportPeriod.ALL);
            periodComboBox.valueProperty().addListener((obs, oldV, newV) -> rebuildReport());
        }
        if (instructorComboBox != null) {
            instructorComboBox.valueProperty().addListener((obs, oldV, newV) -> rebuildReport());
        }
        if (searchField != null) {
            searchField.textProperty().addListener((obs, oldV, newV) -> rebuildReport());
        }
    }

    @FXML
    private void reloadDataFromDatabase() {
        hideBanner();
        try {
            if (currentUser == null || !currentUser.isActive()
                    || (!isAdmin && !"EMPLOYEE".equalsIgnoreCase(currentUser.getRoleName())
                                 && !"INSTRUCTOR".equalsIgnoreCase(currentUser.getRoleName()))) {
                allInstructors = List.of();
                allCandidates = List.of();
                allLessons = List.of();
                allExams = List.of();
                allPayments = List.of();
                lockedInstructorId = -1;
                configureInstructorUIForInstructor("Nema pristupa");
                showBanner("Nema pristupa izvještajima za ovaj račun.", true);
                rebuildReport();
                return;
            }

            if (!isAdmin) {
                Optional<Instructor> myInst = instructorDAO.findByUserId(currentUser.getUserId())
                        .filter(Instructor::isActive);
                if (myInst.isPresent()) {
                    Instructor inst = myInst.get();
                    allInstructors = List.of(inst);
                    lockedInstructorId = inst.getInstructorId();
                    String myName = (safe(inst.getFirstName()) + " " + safe(inst.getLastName())).trim();
                    if (!myName.isEmpty()) {
                        currentOperatorName = myName;
                    }
                    allCandidates = candidateDAO.findByInstructorId(lockedInstructorId);
                    allLessons = lessonDAO.findByInstructorId(lockedInstructorId);
                    allExams = examService.findByInstructorId(lockedInstructorId);
                    allPayments = paymentDAO.findByInstructorId(lockedInstructorId);
                    configureInstructorUIForInstructor(myName.isEmpty() ? "Moji podaci" : myName);
                } else {
                    allInstructors = List.of();
                    lockedInstructorId = -1;
                    allCandidates = List.of();
                    allLessons = List.of();
                    allExams = List.of();
                    allPayments = List.of();
                    configureInstructorUIForInstructor("Nije povezan profil instruktora");
                }
            } else {
                lockedInstructorId = null;
                allInstructors = instructorDAO.findAll();
                allCandidates = candidateDAO.findAll();
                allLessons = lessonDAO.findAll();
                allExams = examService.findAll();
                allPayments = paymentDAO.findAll();
                configureInstructorUIForAdmin();
            }
        } catch (RuntimeException ex) {
            allInstructors = List.of();
            allCandidates = List.of();
            allLessons = List.of();
            allExams = List.of();
            allPayments = List.of();
            showBanner("Greška pri učitavanju podataka iz baze: " + safeMessage(ex), true);
        }
        rebuildReport();
    }

    private void configureInstructorUIForAdmin() {
        if (heroTitleLabel != null) {
            heroTitleLabel.setText("Izvještaji autoškole");
        }
        if (heroSubtitleLabel != null) {
            heroSubtitleLabel.setText("Finansijski, radni i ispitni pregled za cijelu autoškolu ili pojedinog instruktora");
        }
        if (instructorFilterBox != null) {
            instructorFilterBox.setVisible(true);
            instructorFilterBox.setManaged(true);
        }
        if (instructorComboBox != null) {
            List<InstructorOption> options = new ArrayList<>();
            options.add(new InstructorOption(null, "Svi instruktori (cijela škola)"));
            for (Instructor i : allInstructors) {
                String name = (safe(i.getFirstName()) + " " + safe(i.getLastName())).trim();
                options.add(new InstructorOption(i.getInstructorId(), name.isEmpty() ? "Instruktor #" + i.getInstructorId() : name));
            }
            InstructorOption prev = instructorComboBox.getValue();
            instructorComboBox.setItems(FXCollections.observableArrayList(options));
            instructorComboBox.setDisable(false);
            if (prev != null) {
                options.stream()
                        .filter(o -> (prev.instructorId() == null && o.instructorId() == null)
                                || (prev.instructorId() != null && prev.instructorId().equals(o.instructorId())))
                        .findFirst()
                        .ifPresentOrElse(instructorComboBox::setValue, () -> instructorComboBox.setValue(options.get(0)));
            } else {
                instructorComboBox.setValue(options.get(0));
            }
        }
    }

    private void configureInstructorUIForInstructor(String instructorName) {
        if (heroTitleLabel != null) {
            heroTitleLabel.setText("Moji izvještaji");
        }
        if (heroSubtitleLabel != null) {
            heroSubtitleLabel.setText("Pregled isključivo Vaših kandidata, realizovanih časova, uplata i rezultata ispita");
        }
        if (instructorComboBox != null) {
            InstructorOption self = new InstructorOption(lockedInstructorId, instructorName);
            instructorComboBox.setItems(FXCollections.observableArrayList(self));
            instructorComboBox.setValue(self);
            instructorComboBox.setDisable(true);
        }
        if (instructorFilterBox != null) {
            instructorFilterBox.setVisible(true);
            instructorFilterBox.setManaged(true);
        }
    }

    @FXML
    private void selectFinanceTab() {
        activeTab = ReportTab.FINANCE;
        updateTabStyles();
        rebuildReport();
    }

    @FXML
    private void selectCandidatesTab() {
        activeTab = ReportTab.CANDIDATES;
        updateTabStyles();
        rebuildReport();
    }

    @FXML
    private void selectInstructorsTab() {
        if (!isAdmin) return;
        activeTab = ReportTab.INSTRUCTORS;
        updateTabStyles();
        rebuildReport();
    }

    @FXML
    private void selectWorkloadTab() {
        activeTab = ReportTab.WORKLOAD;
        updateTabStyles();
        rebuildReport();
    }

    @FXML
    private void selectExamsTab() {
        activeTab = ReportTab.EXAMS;
        updateTabStyles();
        rebuildReport();
    }

    private void updateTabStyles() {
        setTabActive(tabFinanceBtn, activeTab == ReportTab.FINANCE);
        setTabActive(tabCandidatesBtn, activeTab == ReportTab.CANDIDATES);
        setTabActive(tabInstructorsBtn, activeTab == ReportTab.INSTRUCTORS);
        setTabActive(tabWorkloadBtn, activeTab == ReportTab.WORKLOAD);
        setTabActive(tabExamsBtn, activeTab == ReportTab.EXAMS);
    }

    private void setTabActive(Button btn, boolean active) {
        if (btn == null) return;
        btn.getStyleClass().remove("rep-tab-active");
        if (active) {
            btn.getStyleClass().add("rep-tab-active");
        }
    }

    private void rebuildReport() {
        ReportPeriod period = periodComboBox != null && periodComboBox.getValue() != null
                ? periodComboBox.getValue()
                : ReportPeriod.ALL;
        Integer instructorFilter = lockedInstructorId != null
                ? lockedInstructorId
                : (instructorComboBox != null && instructorComboBox.getValue() != null
                ? instructorComboBox.getValue().instructorId()
                : null);
        String query = searchField != null ? searchField.getText() : "";

        currentSnapshot = switch (activeTab) {
            case FINANCE -> reportsService.buildFinanceReport(allCandidates, allPayments, allInstructors, instructorFilter, period, query);
            case CANDIDATES -> reportsService.buildCandidatesReport(allCandidates, allPayments, allInstructors, instructorFilter, period, query);
            case INSTRUCTORS -> reportsService.buildInstructorsReport(allInstructors, allCandidates, allLessons, allExams, instructorFilter, period, query);
            case WORKLOAD -> reportsService.buildWorkloadReport(allCandidates, allLessons, allInstructors, instructorFilter, period, query);
            case EXAMS -> reportsService.buildExamsReport(allExams, allInstructors, instructorFilter, period, query);
        };

        if (heroScopeBadge != null) {
            heroScopeBadge.setText(currentSnapshot.scopeLabel());
        }

        List<KpiMetric> kpis = currentSnapshot.kpis();
        applyKpi(kpi1TitleLabel, kpi1ValueLabel, kpi1NoteLabel, kpis.size() > 0 ? kpis.get(0) : null);
        applyKpi(kpi2TitleLabel, kpi2ValueLabel, kpi2NoteLabel, kpis.size() > 1 ? kpis.get(1) : null);
        applyKpi(kpi3TitleLabel, kpi3ValueLabel, kpi3NoteLabel, kpis.size() > 2 ? kpis.get(2) : null);
        applyKpi(kpi4TitleLabel, kpi4ValueLabel, kpi4NoteLabel, kpis.size() > 3 ? kpis.get(3) : null);

        List<String> headers = currentSnapshot.headers();
        if (headers.size() >= 6) {
            col1.setText(headers.get(0).toUpperCase(Locale.ROOT));
            col2.setText(headers.get(1).toUpperCase(Locale.ROOT));
            col3.setText(headers.get(2).toUpperCase(Locale.ROOT));
            col4.setText(headers.get(3).toUpperCase(Locale.ROOT));
            col5.setText(headers.get(4).toUpperCase(Locale.ROOT));
            col6.setText(headers.get(5).toUpperCase(Locale.ROOT));
        }

        if (reportTable != null) {
            reportTable.setItems(FXCollections.observableArrayList(currentSnapshot.rows()));
        }
        if (footerSummaryLabel != null) {
            footerSummaryLabel.setText(currentSnapshot.summaryFooter());
        }
        if (reportMetaLabel != null) {
            reportMetaLabel.setText("Period: " + currentSnapshot.periodLabel() + "  ·  Prikazano redova: " + currentSnapshot.rows().size());
        }
    }

    private void applyKpi(Label titleLbl, Label valueLbl, Label noteLbl, KpiMetric metric) {
        if (metric == null) return;
        if (titleLbl != null) titleLbl.setText(metric.label().toUpperCase());
        if (valueLbl != null) valueLbl.setText(metric.value());
        if (noteLbl != null) noteLbl.setText(metric.note() != null ? metric.note() : "");
    }

    @FXML
    private void handleExportPdf() {
        if (currentSnapshot == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Sačuvaj PDF izvještaj (PDFBox)");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF dokument (*.pdf)", "*.pdf"));
        chooser.setInitialFileName(buildExportFileName("pdf"));
        File target = chooser.showSaveDialog(resolveWindow());
        if (target == null) {
            return;
        }
        try {
            reportsService.exportPdf(currentSnapshot, currentOperatorName, target.toPath());
            showBanner("PDF izvještaj je uspješno sačuvan: " + target.getName(), false);
        } catch (IOException | RuntimeException ex) {
            showBanner("Greška prilikom izvoza PDF izvještaja: " + safeMessage(ex), true);
        }
    }

    @FXML
    private void handleExportCsv() {
        if (currentSnapshot == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Sačuvaj CSV izvještaj");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV datoteka (*.csv)", "*.csv"));
        chooser.setInitialFileName(buildExportFileName("csv"));
        File target = chooser.showSaveDialog(resolveWindow());
        if (target == null) {
            return;
        }
        try {
            reportsService.exportCsv(currentSnapshot, currentOperatorName, target.toPath());
            showBanner("CSV izvještaj je uspješno sačuvan: " + target.getName(), false);
        } catch (IOException | RuntimeException ex) {
            showBanner("Greška prilikom izvoza CSV izvještaja: " + safeMessage(ex), true);
        }
    }

    @FXML
    private void handleExportExcel() {
        exportOfficeFile("xlsx", "Excel radna sveska (*.xlsx)", "Excel izvještaj je uspješno sačuvan: ",
                (snapshot, author, path) -> reportsService.exportXlsx(snapshot, author, path));
    }

    @FXML
    private void handleExportWord() {
        exportOfficeFile("docx", "Word dokument (*.docx)", "Word izvještaj je uspješno sačuvan: ",
                (snapshot, author, path) -> reportsService.exportDocx(snapshot, author, path));
    }

    private void exportOfficeFile(String extension, String filter, String successPrefix, OfficeExportAction action) {
        if (currentSnapshot == null) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Sačuvaj izvještaj");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(filter, "*." + extension));
        chooser.setInitialFileName(buildExportFileName(extension));
        File target = chooser.showSaveDialog(resolveWindow());
        if (target == null) return;
        try {
            action.export(currentSnapshot, currentOperatorName, target.toPath());
            showBanner(successPrefix + target.getName(), false);
        } catch (IOException | RuntimeException ex) {
            showBanner("Greška prilikom izvoza: " + safeMessage(ex), true);
        }
    }

    @FXML
    private void handlePrintReport() {
        if (reportRoot == null || reportRoot.getScene() == null) return;
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            showBanner("Nije pronađen štampač.", true);
            return;
        }
        if (job.showPrintDialog(resolveWindow())) {
            boolean printed = job.printPage(reportRoot);
            if (printed) {
                job.endJob();
                showBanner("Izvještaj je poslan na štampu.", false);
            } else {
                job.cancelJob();
                showBanner("Štampanje izvještaja nije uspjelo.", true);
            }
        }
    }

    @FunctionalInterface
    private interface OfficeExportAction {
        void export(ReportSnapshot snapshot, String author, java.nio.file.Path destination) throws IOException;
    }

    private String buildExportFileName(String ext) {
        String slug = switch (activeTab) {
            case FINANCE -> "finansijski_izvjestaj";
            case CANDIDATES -> "izvjestaj_kandidati";
            case INSTRUCTORS -> "izvjestaj_instruktori";
            case WORKLOAD -> "izvjestaj_rada_casovi";
            case EXAMS -> "izvjestaj_ispiti";
        };
        String roleTag = isAdmin ? "admin" : "instruktor";
        return "DriveDesk_" + slug + "_" + roleTag + "_" + LocalDate.now() + "." + ext;
    }

    private Window resolveWindow() {
        return reportTable != null && reportTable.getScene() != null
                ? reportTable.getScene().getWindow()
                : null;
    }

    private void showBanner(String message, boolean isError) {
        if (statusBannerLabel == null) return;
        statusBannerLabel.setText(message);
        statusBannerLabel.getStyleClass().removeAll("rep-banner-error", "rep-banner-success");
        statusBannerLabel.getStyleClass().add(isError ? "rep-banner-error" : "rep-banner-success");
        statusBannerLabel.setVisible(true);
        statusBannerLabel.setManaged(true);
    }

    private void hideBanner() {
        if (statusBannerLabel != null) {
            statusBannerLabel.setVisible(false);
            statusBannerLabel.setManaged(false);
        }
    }

    private String safe(String v) {
        return v == null ? "" : v;
    }

    private String safeMessage(Throwable t) {
        return t != null && t.getMessage() != null && !t.getMessage().isBlank()
                ? t.getMessage()
                : "Neočekivana greška.";
    }
}
