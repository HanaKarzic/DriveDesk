package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLVehicleDAO;
import ba.unze.drivedesk.drivedesk.dao.VehicleDAO;
import ba.unze.drivedesk.drivedesk.model.Exam;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.LessonType;
import ba.unze.drivedesk.drivedesk.model.Vehicle;
import ba.unze.drivedesk.drivedesk.service.ExamService;
import ba.unze.drivedesk.drivedesk.service.ThemeManager;
import ba.unze.drivedesk.drivedesk.util.ReportPdfGenerator;
import ba.unze.drivedesk.drivedesk.service.InstructorLessonService;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import ba.unze.drivedesk.drivedesk.model.User;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Reusable printable modal displaying an instructor's weekly schedule
 * (Mon-Sun), KPIs, vehicle assignment, exams notice, and CSV/PDF/Print export.
 */
public final class WeeklyInstructorScheduleDialog {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final String[] DAY_NAMES = {
            "Ponedjeljak", "Utorak", "Srijeda", "Četvrtak", "Petak", "Subota", "Nedjelja"
    };

    private record InstructorOption(int id, String fullName, String categories, String phone, String email) {
        @Override public String toString() { return fullName; }
    }

    private record ScheduleEntry(
            LocalDate date,
            String timeRange,
            String activity,
            String candidate,
            String category,
            int durationMinutes,
            String vehicleOrLocation,
            String status,
            boolean isExam
    ) {}

    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();
    private final VehicleDAO vehicleDAO = new MySQLVehicleDAO();
    private final ExamService examService = new ExamService();

    private LocalDate weekStart;
    private InstructorOption selectedInstructor;
    private List<InstructorOption> instructors = List.of();
    private List<ScheduleEntry> currentEntries = List.of();
    private boolean reportReady;
    private Button csvBtn, printBtn;
    private final InstructorLessonService lessonService = new InstructorLessonService();

    private Stage stage;
    private ComboBox<InstructorOption> instructorCombo;
    private Label weekRangeLabel;
    private VBox printableSheet;

    // Inner banner & cards
    private Label bannerPeriodLabel;
    private Label bannerIssuedLabel;
    private Label infoInstructorName;
    private Label infoInstructorMeta;
    private Label infoVehicleName;
    private Label infoVehicleMeta;
    private Label infoCandidatesCount;
    private Label infoCandidatesMeta;
    private Label kpiTotalLessons;
    private Label kpiTheoryDriving;
    private Label kpiTotalHours;
    private Label kpiExamsCount;
    private Label examNoticeLabel;
    private VBox tableRowsBox;

    private WeeklyInstructorScheduleDialog(LocalDate initialDate) {
        LocalDate base = initialDate != null ? initialDate : LocalDate.of(2026, 11, 30);
        this.weekStart = base.with(DayOfWeek.MONDAY);
    }

    public static void show(Window owner, LocalDate initialDate) {
        WeeklyInstructorScheduleDialog dialog = new WeeklyInstructorScheduleDialog(initialDate);
        try {
            User user = UserSession.getCurrentUser();
            if (user == null || !user.isActive() || !"EMPLOYEE".equals(user.getRoleName())) {
                throw new IllegalStateException("Potrebna je prijava instruktora.");
            }
            Instructor instructor = dialog.instructorDAO.findByUserId(user.getUserId())
                    .filter(Instructor::isActive)
                    .orElseThrow(() -> new IllegalStateException("Instruktorski račun nije aktivan."));
            dialog.open(owner, instructor);
        } catch (RuntimeException ex) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Raspored nije dostupan: " + ex.getMessage());
            if (owner != null) alert.initOwner(owner);
            alert.showAndWait();
        }
    }

    private void open(Window owner, Instructor instructor) {
        selectedInstructor = new InstructorOption(instructor.getInstructorId(),
                instructor.getFirstName() + " " + instructor.getLastName(),
                orDash(instructor.getCategories()), orDash(instructor.getPhone()), orDash(instructor.getEmail()));
        instructors = List.of(selectedInstructor);

        stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) stage.initOwner(owner);
        stage.setTitle("Sedmični raspored instruktora — DriveDesk");
        stage.setMinWidth(980);
        stage.setMinHeight(680);

        VBox root = new VBox(0);
        root.getStyleClass().add("ws-root");
        String css = getClass().getResource("/ba/unze/drivedesk/drivedesk/css/weekly-schedule.css").toExternalForm();
        root.getStylesheets().add(css);

        HBox topBar = buildTopBar();
        printableSheet = buildPrintableSheet();

        ScrollPane scroll = new ScrollPane(printableSheet);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("ws-scroll");
        VBox.setMargin(scroll, new Insets(14, 18, 16, 18));
        VBox.setVgrow(scroll, Priority.ALWAYS);

        root.getChildren().addAll(topBar, scroll);
        Scene scene = new Scene(root, 1080, 760);
        ThemeManager.install(scene);
        stage.setScene(scene);

        refreshSchedule();
        stage.showAndWait();
    }

    private HBox buildTopBar() {
        VBox titleBox = new VBox(2);
        Label title = new Label("Sedmični raspored instruktora");
        title.getStyleClass().add("ws-topbar-title");
        Label sub = new Label("Pregled časova i ispita · PDF i CSV izvoz");
        sub.getStyleClass().add("ws-topbar-sub");
        titleBox.getChildren().addAll(title, sub);

        instructorCombo = new ComboBox<>(FXCollections.observableArrayList(instructors));
        instructorCombo.getStyleClass().add("ws-instructor-combo");
        instructorCombo.setPrefWidth(210);
        instructorCombo.setValue(selectedInstructor);
        instructorCombo.setDisable(true);
        instructorCombo.setOnAction(e -> {
            if (instructorCombo.getValue() != null) {
                selectedInstructor = instructorCombo.getValue();
                refreshSchedule();
            }
        });

        Button prevBtn = new Button("‹");
        prevBtn.getStyleClass().add("ws-nav-arrow");
        prevBtn.setOnAction(e -> { weekStart = weekStart.minusWeeks(1); refreshSchedule(); });

        weekRangeLabel = new Label();
        weekRangeLabel.getStyleClass().add("ws-week-label");

        Button nextBtn = new Button("›");
        nextBtn.getStyleClass().add("ws-nav-arrow");
        nextBtn.setOnAction(e -> { weekStart = weekStart.plusWeeks(1); refreshSchedule(); });

        HBox weekNav = new HBox(4, prevBtn, weekRangeLabel, nextBtn);
        weekNav.setAlignment(Pos.CENTER);
        weekNav.getStyleClass().add("ws-week-nav");

        csvBtn = new Button("CSV");
        csvBtn.getStyleClass().add("ws-btn-csv");
        csvBtn.setOnAction(e -> exportCsv());

        printBtn = new Button("PDF");
        printBtn.getStyleClass().add("ws-btn-print");
        printBtn.setOnAction(e -> printOrExportPdf());

        Button closeBtn = new Button("✕");
        closeBtn.getStyleClass().add("ws-btn-close");
        closeBtn.setOnAction(e -> stage.close());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bar = new HBox(10, titleBox, spacer, instructorCombo, weekNav, csvBtn, printBtn, closeBtn);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("ws-topbar");
        return bar;
    }

    private VBox buildPrintableSheet() {
        // Inner school banner
        Label school = new Label("AUTOŠKOLA DRIVEDESK ZENICA  •  UL. ŠKOLSKA 14, 72000 ZENICA");
        school.getStyleClass().add("ws-doc-school");
        Label docTitle = new Label("Sedmični raspored instruktora");
        docTitle.getStyleClass().add("ws-doc-title");
        bannerPeriodLabel = new Label();
        bannerPeriodLabel.getStyleClass().add("ws-doc-meta");
        VBox leftBanner = new VBox(3, school, docTitle, bannerPeriodLabel);

        Label phone = new Label("Tel: +387 32 555 120  •  info@drivedesk.ba");
        phone.getStyleClass().add("ws-doc-meta");
        bannerIssuedLabel = new Label();
        bannerIssuedLabel.getStyleClass().add("ws-doc-meta");
        VBox rightBanner = new VBox(3, phone, bannerIssuedLabel);
        rightBanner.setAlignment(Pos.CENTER_RIGHT);

        Region bSpacer = new Region();
        HBox.setHgrow(bSpacer, Priority.ALWAYS);
        HBox banner = new HBox(12, leftBanner, bSpacer, rightBanner);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().add("ws-doc-banner");

        // 3 info cards
        infoInstructorName = new Label("—"); infoInstructorName.getStyleClass().add("ws-card-main");
        infoInstructorMeta = new Label("—"); infoInstructorMeta.getStyleClass().add("ws-card-sub"); infoInstructorMeta.setWrapText(true);
        VBox c1 = infoCard("INSTRUKTOR & KATEGORIJE", infoInstructorName, infoInstructorMeta);

        infoVehicleName = new Label("—"); infoVehicleName.getStyleClass().add("ws-card-main");
        infoVehicleMeta = new Label("—"); infoVehicleMeta.getStyleClass().add("ws-card-sub"); infoVehicleMeta.setWrapText(true);
        VBox c2 = infoCard("ZADUŽENO VOZILO", infoVehicleName, infoVehicleMeta);

        infoCandidatesCount = new Label("—"); infoCandidatesCount.getStyleClass().add("ws-card-main");
        infoCandidatesMeta = new Label("—"); infoCandidatesMeta.getStyleClass().add("ws-card-sub"); infoCandidatesMeta.setWrapText(true);
        VBox c3 = infoCard("ZADUŽENI KANDIDATI", infoCandidatesCount, infoCandidatesMeta);

        HBox infoRow = new HBox(12, c1, c2, c3);

        // 4 KPI cards
        kpiTotalLessons = new Label("0"); kpiTotalLessons.getStyleClass().add("ws-kpi-value");
        VBox k1 = kpiCard("UKUPNO ČASOVA U SEDMICI", kpiTotalLessons, "ws-kpi-indigo");
        kpiTheoryDriving = new Label("0 / 0"); kpiTheoryDriving.getStyleClass().add("ws-kpi-value");
        VBox k2 = kpiCard("TEORIJA / VOŽNJA", kpiTheoryDriving, "ws-kpi-blue");
        kpiTotalHours = new Label("0.0 h"); kpiTotalHours.getStyleClass().add("ws-kpi-value");
        VBox k3 = kpiCard("UKUPNO TRAJANJE SEDMICE", kpiTotalHours, "ws-kpi-emerald");
        kpiExamsCount = new Label("0"); kpiExamsCount.getStyleClass().add("ws-kpi-value");
        VBox k4 = kpiCard("ISPITI U SEDMICI", kpiExamsCount, "ws-kpi-amber");
        HBox kpiRow = new HBox(12, k1, k2, k3, k4);

        // Yellow exam notice bar
        examNoticeLabel = new Label("Nema zakazanih ispita u ovoj sedmici.");
        examNoticeLabel.getStyleClass().add("ws-notice-text");
        examNoticeLabel.setWrapText(true);
        HBox noticeBar = new HBox(8, examNoticeLabel);
        noticeBar.setAlignment(Pos.CENTER_LEFT);
        noticeBar.getStyleClass().add("ws-notice-bar");

        // Weekly table
        GridPane header = buildTableGrid();
        header.getStyleClass().add("ws-table-header");
        String[] headers = {"DAN & DATUM", "VRIJEME", "AKTIVNOST & KANDIDAT", "KAT.", "TRAJANJE", "VOZILO / LOKACIJA", "STATUS"};
        for (int i = 0; i < headers.length; i++) {
            Label h = new Label(headers[i]);
            GridPane.setColumnIndex(h, i);
            header.getChildren().add(h);
        }
        tableRowsBox = new VBox(0);
        VBox tableBox = new VBox(0, header, tableRowsBox);
        tableBox.getStyleClass().add("ws-table-box");

        VBox sheet = new VBox(14, banner, infoRow, kpiRow, noticeBar, tableBox);
        sheet.getStyleClass().add("ws-sheet");
        return sheet;
    }

    private VBox infoCard(String kicker, Label main, Label sub) {
        Label k = new Label(kicker);
        k.getStyleClass().add("ws-card-kicker");
        VBox card = new VBox(4, k, main, sub);
        card.getStyleClass().add("ws-info-card");
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setPrefWidth(0);
        return card;
    }

    private VBox kpiCard(String title, Label value, String accentClass) {
        Label k = new Label(title);
        k.getStyleClass().add("ws-card-kicker");
        VBox card = new VBox(4, k, value);
        card.getStyleClass().addAll("ws-kpi-card", accentClass);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setPrefWidth(0);
        return card;
    }

    private GridPane buildTableGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(8);
        double[] widths = {15, 12, 24, 6, 9, 20, 14};
        for (double w : widths) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(w);
            grid.getColumnConstraints().add(cc);
        }
        return grid;
    }

    private static String orDash(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    private void refreshSchedule() {
        LocalDate weekEnd = weekStart.plusDays(6);
        String rangeText = weekStart.format(DATE_FMT) + " – " + weekEnd.format(DATE_FMT);
        weekRangeLabel.setText(rangeText);
        bannerPeriodLabel.setText("Period: " + rangeText + "  •  Radna sedmica (Pon – Ned)");
        bannerIssuedLabel.setText("Datum izdavanja: " + LocalDate.now().format(DATE_FMT));

        String vehicleSummary = "Nema zaduženog vozila";
        String vehicleMeta = "—";
        int assignedCandidates = 0;
        String candidatesPreview = "Nema aktivnih kandidata";
        List<ScheduleEntry> entries = new ArrayList<>();
        reportReady = false;
        infoInstructorName.setText(selectedInstructor.fullName());
        infoInstructorMeta.setText("Kategorije: " + selectedInstructor.categories()
                + "  •  " + selectedInstructor.phone() + "\n" + selectedInstructor.email());

        String warning = "";
        try {
            var overview = lessonService.loadOverview();
            var activeCandidates = overview.activeCandidates();
            assignedCandidates = activeCandidates.size();
            if (assignedCandidates > 0) {
                candidatesPreview = activeCandidates.stream().limit(3)
                        .map(InstructorLessonService::fullName)
                        .reduce((a, b) -> a + ", " + b).orElse("");
                if (assignedCandidates > 3) candidatesPreview += " +" + (assignedCandidates - 3);
            }
            for (var entry : overview.lessons()) {
                Lesson lesson = entry.lesson();
                LocalDateTime dt = lesson.getLessonDate();
                if (dt == null || dt.toLocalDate().isBefore(weekStart)
                        || dt.toLocalDate().isAfter(weekEnd)) continue;
                int mins = lesson.getDurationMinutes() == null ? 0 : Math.max(0, lesson.getDurationMinutes());
                String timeRange = dt.format(TIME_FMT) + (mins > 0 ? " – " + dt.plusMinutes(mins).format(TIME_FMT) : "");
                String type = lesson.getLessonType() == LessonType.THEORY ? "Teorija" : "Vožnja";
                String status = lesson.getLessonStatus() == null ? "—" : switch (lesson.getLessonStatus()) {
                    case COMPLETED -> "Održan";
                    case CANCELLED -> "Otkazan";
                    case SCHEDULED -> "Zakazan";
                };
                entries.add(new ScheduleEntry(dt.toLocalDate(), timeRange, type,
                        entry.candidateName(), entry.categoryCode(), mins, orDash(lesson.getVehicle()), status, false));
            }
            for (Exam ex : examService.findByInstructorId(selectedInstructor.id())) {
                if (ex.getExamDate() == null) continue;
                LocalDate d = ex.getExamDate().toLocalDate();
                if (d.isBefore(weekStart) || d.isAfter(weekEnd)) continue;
                entries.add(new ScheduleEntry(d, ex.getExamDate().format(TIME_FMT),
                        "Ispit: " + (ex.getExamType() != null ? ex.getExamType().getBadgeLabel() : "Polaganje"),
                        orDash(ex.getCandidateName()), orDash(ex.getCategoryCode()), 0, "—",
                        ex.getStatus() != null ? ex.getStatus().getLabel() : "—", true));
            }
            reportReady = true;
        } catch (RuntimeException ex) {
            entries.clear();
            candidatesPreview = "Podaci nisu učitani.";
            assignedCandidates = 0;
            warning = "Greška pri učitavanju časova ili ispita. Provjerite bazu.";
        }
        try {
            List<Vehicle> vehicles = vehicleDAO.findByInstructorId(selectedInstructor.id());
            if (!vehicles.isEmpty()) {
                vehicleSummary = vehicles.stream().map(v -> v.getDisplayName() + " • " + v.getPlate())
                        .reduce((a, b) -> a + ", " + b).orElse("—");
                vehicleMeta = vehicles.size() + " zaduženih vozila";
            }
        } catch (RuntimeException ex) {
            vehicleSummary = "Vozila nisu učitana";
            vehicleMeta = "Provjerite 20_vehicle_fleet.sql i bazu";
        }

        entries.sort(Comparator.comparing(ScheduleEntry::date).thenComparing(ScheduleEntry::timeRange));
        currentEntries = entries;

        infoVehicleName.setText(vehicleSummary);
        infoVehicleMeta.setText(vehicleMeta);
        infoCandidatesCount.setText(reportReady ? assignedCandidates + " aktivnih kandidata" : "—");
        infoCandidatesMeta.setText(candidatesPreview);

        long lessonsOnly = entries.stream().filter(e -> !e.isExam()).count();
        long theory = entries.stream().filter(e -> !e.isExam() && e.activity().toLowerCase(Locale.ROOT).contains("teorij")).count();
        long driving = lessonsOnly - theory;
        int totalMins = entries.stream().mapToInt(ScheduleEntry::durationMinutes).sum();
        List<ScheduleEntry> exams = entries.stream().filter(ScheduleEntry::isExam).toList();

        kpiTotalLessons.setText(String.valueOf(lessonsOnly));
        kpiTheoryDriving.setText(theory + " / " + driving);
        kpiTotalHours.setText(String.format(Locale.US, "%.1f h (poznato)", totalMins / 60.0));
        kpiExamsCount.setText(String.valueOf(exams.size()));

        if (exams.isEmpty()) {
            examNoticeLabel.setText("Napomena: Nema zakazanih ispita za ovu sedmicu.");
        } else {
            StringBuilder sb = new StringBuilder("Ispiti u ovoj sedmici: ");
            for (int i = 0; i < exams.size(); i++) {
                ScheduleEntry ex = exams.get(i);
                if (i > 0) sb.append("  •  ");
                sb.append(ex.date().format(DATE_FMT)).append(" (").append(ex.timeRange()).append(") — ")
                        .append(ex.candidate()).append(" [").append(ex.activity()).append("]");
            }
            examNoticeLabel.setText(sb.toString());
        }

        csvBtn.setDisable(!reportReady);
        printBtn.setDisable(!reportReady);
        if (!reportReady) {
            examNoticeLabel.setText(warning);
            kpiTotalLessons.setText("—");
            kpiTheoryDriving.setText("—");
            kpiTotalHours.setText("—");
            kpiExamsCount.setText("—");
            tableRowsBox.getChildren().setAll(styled(warning, "ws-empty-text"));
        } else renderTable(entries);
    }

    private void renderTable(List<ScheduleEntry> entries) {
        tableRowsBox.getChildren().clear();
        for (int i = 0; i < 7; i++) {
            LocalDate day = weekStart.plusDays(i);
            String dayLabel = DAY_NAMES[i];
            List<ScheduleEntry> dayEntries = entries.stream().filter(e -> e.date().equals(day)).toList();

            if (dayEntries.isEmpty()) {
                GridPane row = buildTableGrid();
                row.getStyleClass().addAll("ws-row", "ws-row-empty");
                VBox dayBox = new VBox(1, styled(dayLabel, "ws-day-name"), styled(day.format(DATE_FMT), "ws-day-date"));
                GridPane.setColumnIndex(dayBox, 0);
                Label empty = styled("Nema zakazanih termina za ovaj dan", "ws-empty-text");
                GridPane.setColumnIndex(empty, 1);
                GridPane.setColumnSpan(empty, 6);
                row.getChildren().addAll(dayBox, empty);
                tableRowsBox.getChildren().add(row);
            } else {
                for (int j = 0; j < dayEntries.size(); j++) {
                    ScheduleEntry e = dayEntries.get(j);
                    GridPane row = buildTableGrid();
                    row.getStyleClass().add("ws-row");
                    if ((i + j) % 2 == 1) row.getStyleClass().add("ws-row-alt");

                    VBox dayBox = new VBox(1,
                            styled(j == 0 ? dayLabel : "", "ws-day-name"),
                            styled(j == 0 ? day.format(DATE_FMT) : "", "ws-day-date"));
                    Label time = styled(e.timeRange(), "ws-cell-bold");
                    VBox act = new VBox(1, styled(e.activity(), "ws-cell-bold"), styled(e.candidate(), "ws-day-date"));
                    Label cat = styled(e.category(), "ws-cat-chip");
                    Label dur = styled((e.durationMinutes() > 0 ? e.durationMinutes() + " min" : "—"), "ws-cell-text");
                    Label loc = styled(e.vehicleOrLocation(), "ws-cell-text");
                    Label status = styled(e.status(), "ws-pill");
                    status.getStyleClass().add(statusStyle(e.status()));

                    GridPane.setColumnIndex(dayBox, 0);
                    GridPane.setColumnIndex(time, 1);
                    GridPane.setColumnIndex(act, 2);
                    GridPane.setColumnIndex(cat, 3);
                    GridPane.setColumnIndex(dur, 4);
                    GridPane.setColumnIndex(loc, 5);
                    GridPane.setColumnIndex(status, 6);
                    row.getChildren().addAll(dayBox, time, act, cat, dur, loc, status);
                    tableRowsBox.getChildren().add(row);
                }
            }
        }
    }

    private String statusStyle(String status) {
        String s = status == null ? "" : status.toLowerCase(Locale.ROOT);
        if (s.contains("održan") || s.contains("polož") || s.contains("završen")) return "ws-pill-green";
        if (s.contains("otkaz") || s.contains("nije polož") || s.contains("pao")) return "ws-pill-red";
        if (s.contains("toku")) return "ws-pill-blue";
        return "ws-pill-orange";
    }

    private Label styled(String text, String styleClass) {
        Label l = new Label(text);
        l.getStyleClass().add(styleClass);
        return l;
    }

    private static String csv(String value) {
        String safe = value == null ? "" : value;
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) safe = "'" + safe;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private void exportCsv() {
        if (!reportReady) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Izvezi sedmični raspored instruktora (CSV)");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV datoteka (*.csv)", "*.csv"));
        chooser.setInitialFileName("sedmicni_raspored_instruktora_" + weekStart + ".csv");
        File file = chooser.showSaveDialog(stage);
        if (file == null) return;
        StringBuilder sb = new StringBuilder("\uFEFFDan;Datum;Vrijeme;Aktivnost;Kandidat;Kategorija;Trajanje (min);Vozilo / Lokacija;Status\n");
        for (int i = 0; i < 7; i++) {
            LocalDate day = weekStart.plusDays(i);
            String dayName = DAY_NAMES[i];
            List<ScheduleEntry> list = currentEntries.stream().filter(e -> e.date().equals(day)).toList();
            if (list.isEmpty()) {
                sb.append(dayName).append(';').append(day.format(DATE_FMT)).append(";—;Nema zakazanih termina za ovaj dan;—;—;—;—;—\n");
            } else {
                for (ScheduleEntry e : list) {
                    sb.append(dayName).append(';')
                            .append(day.format(DATE_FMT)).append(';')
                            .append(csv(e.timeRange())).append(';')
                            .append(csv(e.activity())).append(';')
                            .append(csv(e.candidate())).append(';')
                            .append(csv(e.category())).append(';')
                            .append(e.durationMinutes() > 0 ? String.valueOf(e.durationMinutes()) : "—").append(';')
                            .append(csv(e.vehicleOrLocation())).append(';')
                            .append(csv(e.status())).append('\n');
                }
            }
        }
        try {
            Files.writeString(file.toPath(), sb.toString(), StandardCharsets.UTF_8);
            showInfo("CSV izvoz završen", "Raspored je sačuvan u: " + file.getName());
        } catch (IOException ex) {
            showInfo("Greška", "Nije moguće sačuvati CSV datoteku: " + ex.getMessage());
        }
    }

    private void printOrExportPdf() {
        if (!reportReady) return;
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Sačuvaj sedmični raspored kao PDF");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF dokument (*.pdf)", "*.pdf"));
        chooser.setInitialFileName("sedmicni_raspored_instruktora_" + weekStart + ".pdf");
        File file = chooser.showSaveDialog(stage);
        if (file == null) return;
        try {
            List<String> lines = new ArrayList<>();
            lines.add("Instruktor: " + (selectedInstructor != null ? selectedInstructor.fullName() : "—"));
            lines.add("Period: " + weekStart.format(DATE_FMT) + " - " + weekStart.plusDays(6).format(DATE_FMT));
            lines.add("Vozilo: " + infoVehicleName.getText() + "   |   Kandidati: " + infoCandidatesCount.getText());
            lines.add("Ukupno casova: " + kpiTotalLessons.getText() + "   |   Teorija/Voznja: " + kpiTheoryDriving.getText() + "   |   Trajanje: " + kpiTotalHours.getText());
            lines.add("----------------------------------------------------------------------");
            lines.add("DAN I DATUM | VRIJEME | AKTIVNOST | KAT | TRAJANJE | STATUS");
            for (int i = 0; i < 7; i++) {
                LocalDate day = weekStart.plusDays(i);
                List<ScheduleEntry> list = currentEntries.stream().filter(e -> e.date().equals(day)).toList();
                if (list.isEmpty()) {
                    lines.add(DAY_NAMES[i] + " " + day.format(DATE_FMT) + " | - | Nema zakazanih termina za ovaj dan | - | - | -");
                } else {
                    for (ScheduleEntry e : list) {
                        lines.add(DAY_NAMES[i] + " " + day.format(DATE_FMT) + " | " + e.timeRange() + " | "
                                + e.activity() + " (" + e.candidate() + ") | " + e.category() + " | "
                                + (e.durationMinutes() > 0 ? e.durationMinutes() + " min" : "—") + " | " + e.status());
                    }
                }
            }
            byte[] pdf = ReportPdfGenerator.createMultiPagePdf(
                    "Sedmicni raspored instruktora",
                    "Autoškola DriveDesk",
                    LocalDate.now(),
                    lines
            );
            Files.write(file.toPath(), pdf);
            showInfo("PDF sačuvan", "Raspored je sačuvan u: " + file.getName());
        } catch (IOException | RuntimeException ex) {
            showInfo("Greška", "Nije moguće sačuvati PDF: " + ex.getMessage());
        }
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setOnShown(e -> ThemeManager.install(alert.getDialogPane().getScene()));
        alert.showAndWait();
    }
}
