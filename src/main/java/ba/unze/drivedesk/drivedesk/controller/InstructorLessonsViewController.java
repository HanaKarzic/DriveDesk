package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.LessonType;
import ba.unze.drivedesk.drivedesk.service.InstructorLessonService;
import ba.unze.drivedesk.drivedesk.service.InstructorLessonService.LessonEntry;
import javafx.fxml.FXML;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Region;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Evidencija casova prijavljenog instruktora i postojeci animirani prikaz. */
public class InstructorLessonsViewController {
    @FXML private StackPane lessonPageRoot;
    @FXML private VBox lessonsPage;
    @FXML private StackPane lessonsHero;
    @FXML private StackPane lessonOverlay;
    @FXML private Region lessonBackdrop;
    @FXML private VBox lessonDrawer;
    @FXML private InstructorLessonDialogController lessonDialogController;
    @FXML private VBox demoLessonsTable;
    @FXML private Label demoLessonsCount;
    @FXML private StackPane todayStatCard;
    @FXML private Pane todayDecorPane;
    @FXML private Circle todayMovingCircle;
    @FXML private Pane weekDecorPane;
    @FXML private Pane heldDecorPane;
    @FXML private Pane cancelledDecorPane;
    private Timeline todayCircleTimeline;

    @FXML private Label loadErrorLabel;
    @FXML private Label todayCount, weekCount, heldCount, cancelledCount;
    @FXML private Label nextHeading, nextTitle, nextDetails, nextBadge, participantCount;
    @FXML private HBox participantChips;
    @FXML private GridPane weekGrid, miniCalendar;
    @FXML private Label weekRange, calendarMonth, dailyTitle, dailyCount, historyCount;
    @FXML private VBox dailyLessonsBox;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> typeFilter, statusFilter;
    @FXML private DatePicker fromDate, toDate;
    @FXML private Button previousPageButton, nextPageButton;
    @FXML private Label pageLabel;
    @FXML private Label progressCandidate, progressCategory, progressValue, progressText;
    @FXML private HBox progressTrack, chartBars;
    @FXML private Region progressFill;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd.MM.");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd.MM. HH:mm");
    private static final int PAGE_SIZE = 10;

    private final InstructorLessonService service = new InstructorLessonService();
    private List<LessonEntry> entries = List.of();
    private List<Candidate> activeCandidates = List.of();
    private LessonEntry nextLesson;
    private boolean loadFailed;
    private int page;
    private LocalDate weekStart = monday(LocalDate.now());
    private LocalDate selectedDay = LocalDate.now();
    private YearMonth shownMonth = YearMonth.from(selectedDay);

    @FXML
    private void initialize() {
        DashboardController.addHeaderDecoration(lessonsHero);
        clipDecorations(todayDecorPane, weekDecorPane, heldDecorPane, cancelledDecorPane);
        animateTodayCardCircle();
        lessonDialogController.setOnClose(this::closeLessonDialog);
        lessonDialogController.setOnSaved(this::afterSave);
        typeFilter.setValue("Svi tipovi časova");
        statusFilter.setValue("Svi statusi");
        searchField.textProperty().addListener((obs, oldValue, newValue) -> filtersChanged());
        typeFilter.valueProperty().addListener((obs, oldValue, newValue) -> filtersChanged());
        statusFilter.valueProperty().addListener((obs, oldValue, newValue) -> filtersChanged());
        fromDate.valueProperty().addListener((obs, oldValue, newValue) -> filtersChanged());
        toDate.valueProperty().addListener((obs, oldValue, newValue) -> filtersChanged());
        reloadLessons();
        lessonBackdrop.setStyle("-fx-background-color: rgba(16, 16, 40, 0.50);");
        playEntranceAnimation();
    }

    private void clipDecorations(Pane... panes) {
        for (Pane pane : panes) {
            if (pane == null) continue;
            Rectangle clip = new Rectangle();
            clip.widthProperty().bind(pane.widthProperty());
            clip.heightProperty().bind(pane.heightProperty());
            clip.setArcWidth(28);
            clip.setArcHeight(28);
            pane.setClip(clip);
            Runnable positionCircles = () -> {
                for (Node node : pane.getChildren()) {
                    if (!(node instanceof Circle circle)) continue;
                    double radius = circle.getRadius();
                    double centerX = radius >= 45 ? pane.getWidth() * 0.60
                            : radius >= 33 ? pane.getWidth() * 0.78 : pane.getWidth() * 0.82;
                    double centerY = radius >= 45 ? pane.getHeight() * 0.48
                            : radius >= 33 ? pane.getHeight() * 0.48 : pane.getHeight() * 0.72;
                    circle.setLayoutX(Math.max(0, centerX - radius));
                    circle.setLayoutY(Math.max(0, centerY - radius));
                }
            };
            pane.widthProperty().addListener((observable, oldValue, newValue) -> positionCircles.run());
            pane.heightProperty().addListener((observable, oldValue, newValue) -> positionCircles.run());
            positionCircles.run();
        }
    }

    private void animateTodayCardCircle() {
        if (todayStatCard == null || todayMovingCircle == null) return;
        todayCircleTimeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(todayMovingCircle.translateXProperty(), -8.0, Interpolator.EASE_BOTH),
                        new KeyValue(todayMovingCircle.opacityProperty(), 0.45, Interpolator.EASE_BOTH)),
                new KeyFrame(Duration.seconds(4.5),
                        new KeyValue(todayMovingCircle.translateXProperty(), 14.0, Interpolator.EASE_BOTH),
                        new KeyValue(todayMovingCircle.opacityProperty(), 0.85, Interpolator.EASE_BOTH)));
        todayCircleTimeline.setAutoReverse(true);
        todayCircleTimeline.setCycleCount(Timeline.INDEFINITE);
        todayStatCard.sceneProperty().addListener((observable, previous, current) -> {
            if (current == null) todayCircleTimeline.stop();
            else todayCircleTimeline.play();
        });
        if (todayStatCard.getScene() != null) todayCircleTimeline.play();
    }

    @FXML
    private void openLessonDialog() {
        lessonDialogController.prepareNewLesson();
        lessonOverlay.setManaged(true);
        lessonOverlay.setVisible(true);
        lessonOverlay.setOpacity(0);
        lessonDrawer.setOpacity(1);
        lessonDrawer.setTranslateX(24);
        FadeTransition fade = new FadeTransition(Duration.millis(190), lessonOverlay);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setInterpolator(Interpolator.EASE_OUT);
        TranslateTransition slide = new TranslateTransition(Duration.millis(240), lessonDrawer);
        slide.setFromX(24);
        slide.setToX(0);
        new ParallelTransition(fade, slide).play();
    }

    @FXML
    private void closeLessonDialog() {
        if (lessonOverlay == null) return;
        FadeTransition fade = new FadeTransition(Duration.millis(150), lessonOverlay);
        fade.setFromValue(lessonOverlay.getOpacity());
        fade.setToValue(0);
        fade.setInterpolator(Interpolator.EASE_IN);
        TranslateTransition slide = new TranslateTransition(Duration.millis(170), lessonDrawer);
        slide.setToX(24);
        slide.setInterpolator(Interpolator.EASE_IN);
        ParallelTransition close = new ParallelTransition(fade, slide);
        close.setOnFinished(event -> {
            lessonOverlay.setVisible(false);
            lessonOverlay.setManaged(false);
            lessonDrawer.setTranslateX(0);
            lessonOverlay.setOpacity(1);
        });
        close.play();
    }

    /** Ucitava stvarne zapise i osvjezava sve prikaze bez promjene dizajna. */
    @FXML
    private void reloadLessons() {
        loadErrorLabel.setVisible(false);
        loadErrorLabel.setManaged(false);
        loadFailed = false;
        try {
            var overview = service.loadOverview();
            entries = overview.lessons();
            activeCandidates = overview.activeCandidates();
        } catch (RuntimeException e) {
            e.printStackTrace();
            entries = List.of();
            activeCandidates = List.of();
            loadFailed = true;
            loadErrorLabel.setText("Učitavanje časova nije uspjelo. Provjerite prijavu, konekciju i SQL migracije.");
            loadErrorLabel.setManaged(true);
            loadErrorLabel.setVisible(true);
        }
        renderSummary();
        renderWeek();
        renderCalendar();
        renderDay();
        renderTable();
        renderProgress();
        renderChart();
    }

    private void afterSave() {
        // Ponovno citanje baze nakon INSERT-a; nema lokalnog demo zapisa.
        clearFilters();
        reloadLessons();
    }

    private static LocalDate dateOf(LessonEntry entry) {
        return entry.lesson().getLessonDate().toLocalDate();
    }

    private static boolean isStatus(LessonEntry entry, LessonStatus status) {
        return entry.lesson().getLessonStatus() == status;
    }

    private static String typeLabel(LessonEntry entry) {
        return entry.lesson().getLessonType() == LessonType.PRACTICAL ? "Vožnja" : "Teorija";
    }

    private static String statusLabel(LessonEntry entry) {
        return switch (entry.lesson().getLessonStatus()) {
            case SCHEDULED -> "Zakazan";
            case COMPLETED -> "Održan";
            case CANCELLED -> "Otkazan";
        };
    }

    private static String durationLabel(Lesson lesson) {
        return lesson.getDurationMinutes() == null ? "—" : lesson.getDurationMinutes() + " min";
    }

    private static String textOrDash(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    private static LocalDate monday(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private static boolean inWeek(LessonEntry entry, LocalDate start) {
        return !dateOf(entry).isBefore(start) && dateOf(entry).isBefore(start.plusWeeks(1));
    }

    private void renderSummary() {
        LocalDate today = LocalDate.now();
        LocalDate start = monday(today);
        LocalDateTime now = LocalDateTime.now();
        todayCount.setText(countLabel(entries.stream()
                .filter(e -> dateOf(e).equals(today) && isStatus(e, LessonStatus.SCHEDULED)).count()));
        weekCount.setText(countLabel(entries.stream()
                .filter(e -> inWeek(e, start) && isStatus(e, LessonStatus.SCHEDULED)).count()));
        heldCount.setText(countLabel(entries.stream().filter(e -> isStatus(e, LessonStatus.COMPLETED)).count()));
        cancelledCount.setText(countLabel(entries.stream().filter(e -> isStatus(e, LessonStatus.CANCELLED)).count()));
        participantCount.setText(countLabel(activeCandidates.size()));

        nextLesson = entries.stream()
                .filter(e -> isStatus(e, LessonStatus.SCHEDULED)
                        && !e.lesson().getLessonDate().isBefore(now))
                .min(Comparator.comparing(e -> e.lesson().getLessonDate())).orElse(null);
        nextHeading.setText("SLJEDEĆI ČAS");
        if (nextLesson == null) {
            nextTitle.setText(loadFailed ? "Podaci nisu dostupni" : "Nema nadolazećih časova");
            nextDetails.setText("—");
            nextBadge.setText("—");
        } else {
            Lesson lesson = nextLesson.lesson();
            nextTitle.setText(nextLesson.candidateName() + " — " + typeLabel(nextLesson)
                    + " (" + nextLesson.categoryCode() + ")");
            nextDetails.setText(textOrDash(lesson.getVehicle()) + " · " + durationLabel(lesson));
            nextBadge.setText(lesson.getLessonDate().format(DATE_TIME_FORMAT));
        }

        participantChips.getChildren().clear();
        if (activeCandidates.isEmpty()) {
            participantChips.getChildren().add(new Label(loadFailed ? "—" : "Nema aktivnih kandidata"));
        } else {
            Candidate first = activeCandidates.get(0);
            Label avatar = new Label(initials(InstructorLessonService.fullName(first)));
            avatar.getStyleClass().add("participant-avatar");
            Label name = new Label(first.getFirstName() + " " + initials(first.getLastName()) + ".");
            name.getStyleClass().add("participant-name");
            participantChips.getChildren().addAll(avatar, name);
            if (activeCandidates.size() > 1) {
                Label more = new Label("+" + (activeCandidates.size() - 1));
                more.getStyleClass().add("participant-more");
                participantChips.getChildren().add(more);
            }
        }
    }

    private String countLabel(long value) {
        return loadFailed ? "—" : Long.toString(value);
    }

    @FXML private void previousWeek() { weekStart = weekStart.minusWeeks(1); renderWeek(); }
    @FXML private void nextWeek() { weekStart = weekStart.plusWeeks(1); renderWeek(); }
    @FXML private void currentWeek() { weekStart = monday(LocalDate.now()); renderWeek(); }

    private void renderWeek() {
        weekGrid.getChildren().clear();
        weekRange.setText(weekStart.format(DATE_FORMAT) + " – " + weekStart.plusDays(6).format(DATE_FORMAT));
        String[] days = {"PON", "UTO", "SRI", "ČET", "PET", "SUB", "NED"};
        addGridLabel(weekGrid, "Vrijeme", "week-header-cell", 0, 0);
        for (int day = 0; day < 7; day++) {
            addGridLabel(weekGrid, days[day] + " " + weekStart.plusDays(day).format(SHORT_DATE),
                    "week-header-cell", day + 1, 0);
        }

        List<LessonEntry> week = entries.stream().filter(e -> inWeek(e, weekStart)).toList();
        List<LocalTime> times = week.stream().map(e -> e.lesson().getLessonDate().toLocalTime().withSecond(0).withNano(0))
                .distinct().sorted().toList();
        if (times.isEmpty()) {
            Label message = new Label(loadFailed ? "Podaci nisu dostupni." : "Nema časova u ovoj sedmici.");
            message.getStyleClass().add("schedule-empty-note");
            weekGrid.add(message, 0, 1, 8, 1);
            return;
        }

        for (int i = 0; i < times.size(); i++) {
            LocalTime time = times.get(i);
            addGridLabel(weekGrid, time.format(TIME_FORMAT), "time-label", 0, i + 1);
            for (int day = 0; day < 7; day++) {
                LocalDate date = weekStart.plusDays(day);
                List<LessonEntry> slotEntries = week.stream()
                        .filter(e -> dateOf(e).equals(date)
                                && e.lesson().getLessonDate().toLocalTime().withSecond(0).withNano(0).equals(time))
                        .toList();
                StackPane slot = new StackPane();
                slot.getStyleClass().add("week-slot");
                if (!slotEntries.isEmpty()) {
                    LessonEntry first = slotEntries.get(0);
                    slot.getStyleClass().add(first.lesson().getLessonType() == LessonType.PRACTICAL
                            ? "slot-purple" : "slot-blue");
                    Label label = new Label(slotEntries.size() == 1
                            ? first.candidateName().split(" ")[0] + " · " + first.categoryCode()
                            : slotEntries.size() + " termina");
                    label.getStyleClass().add("week-slot-text");
                    slot.getChildren().add(label);
                    Tooltip.install(slot, new Tooltip(slotEntries.stream()
                            .map(e -> e.candidateName() + " · " + typeLabel(e) + " · " + statusLabel(e))
                            .collect(java.util.stream.Collectors.joining("\n"))));
                }
                weekGrid.add(slot, day + 1, i + 1);
            }
        }
    }

    private void addGridLabel(GridPane grid, String text, String style, int col, int row) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        grid.add(label, col, row);
    }

    @FXML private void previousMonth() { shownMonth = shownMonth.minusMonths(1); renderCalendar(); }
    @FXML private void nextMonth() { shownMonth = shownMonth.plusMonths(1); renderCalendar(); }

    private void renderCalendar() {
        miniCalendar.getChildren().clear();
        calendarMonth.setText(shownMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("bs-BA"))));
        LocalDate start = monday(shownMonth.atDay(1));
        for (int i = 0; i < 42; i++) {
            LocalDate date = start.plusDays(i);
            Label day = new Label(Integer.toString(date.getDayOfMonth()));
            day.getStyleClass().add("calendar-day");
            if (!YearMonth.from(date).equals(shownMonth)) day.getStyleClass().add("calendar-outside");
            if (date.equals(selectedDay)) day.getStyleClass().add("calendar-selected");
            long count = entries.stream().filter(e -> dateOf(e).equals(date)).count();
            if (count > 0) day.setTooltip(new Tooltip(count + " termina"));
            day.setCursor(javafx.scene.Cursor.HAND);
            day.setOnMouseClicked(event -> {
                selectedDay = date;
                shownMonth = YearMonth.from(date);
                renderCalendar();
                renderDay();
            });
            miniCalendar.add(day, i % 7, i / 7);
        }
    }

    private void renderDay() {
        dailyTitle.setText(selectedDay.equals(LocalDate.now())
                ? "Današnji časovi" : "Časovi · " + selectedDay.format(DATE_FORMAT));
        List<LessonEntry> daily = entries.stream().filter(e -> dateOf(e).equals(selectedDay))
                .sorted(Comparator.comparing(e -> e.lesson().getLessonDate())).toList();
        dailyCount.setText(countLabel(daily.size()) + " termina");

        // Prvi element je postojeci naslov: samo redovi ispod njega se mijenjaju.
        dailyLessonsBox.getChildren().remove(1, dailyLessonsBox.getChildren().size());
        if (daily.isEmpty()) {
            Label empty = new Label(loadFailed ? "Podaci nisu dostupni." : "Nema časova za odabrani datum.");
            empty.getStyleClass().add("muted-copy");
            dailyLessonsBox.getChildren().add(empty);
        }
        for (LessonEntry entry : daily) {
            Label time = new Label(entry.lesson().getLessonDate().format(TIME_FORMAT));
            time.getStyleClass().add("time-pill");
            Label name = new Label(entry.candidateName());
            name.getStyleClass().add("empty-row-title");
            Label detail = new Label(typeLabel(entry) + " · " + entry.categoryCode() + " kategorija");
            detail.getStyleClass().add("muted-copy");
            VBox description = new VBox(2, name, detail);
            HBox.setHgrow(description, Priority.ALWAYS);
            Label status = new Label(statusLabel(entry));
            status.getStyleClass().add(statusClass(entry));
            HBox row = new HBox(9, time, description, status);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("today-demo-row");
            dailyLessonsBox.getChildren().add(row);
        }
    }

    private String statusClass(LessonEntry entry) {
        return switch (entry.lesson().getLessonStatus()) {
            case SCHEDULED -> "demo-status-booked";
            case COMPLETED -> "demo-status-done";
            case CANCELLED -> "demo-status-cancelled";
        };
    }

    private void filtersChanged() {
        page = 0;
        renderTable();
    }

    @FXML
    private void clearFilters() {
        searchField.clear();
        typeFilter.setValue("Svi tipovi časova");
        statusFilter.setValue("Svi statusi");
        fromDate.setValue(null);
        toDate.setValue(null);
        filtersChanged();
    }

    @FXML private void previousPage() { if (page > 0) { page--; renderTable(); } }
    @FXML private void nextPage() { if (!nextPageButton.isDisabled()) { page++; renderTable(); } }

    private void renderTable() {
        LocalDate from = fromDate.getValue();
        LocalDate to = toDate.getValue();
        boolean invalidDates = from != null && to != null && from.isAfter(to);
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String type = typeFilter.getValue();
        String status = statusFilter.getValue();
        List<LessonEntry> filtered = invalidDates ? List.of() : entries.stream()
                .filter(e -> query.isBlank() || e.candidateName().toLowerCase(Locale.ROOT).contains(query)
                        || e.jmbg().contains(query))
                .filter(e -> type == null || type.equals("Svi tipovi časova") || typeLabel(e).equals(type))
                .filter(e -> status == null || status.equals("Svi statusi") || statusLabel(e).equals(status))
                .filter(e -> from == null || !dateOf(e).isBefore(from))
                .filter(e -> to == null || !dateOf(e).isAfter(to))
                .sorted(Comparator.comparing((LessonEntry e) -> e.lesson().getLessonDate()).reversed()
                        .thenComparing(e -> e.lesson().getLessonId()))
                .toList();

        int lastPage = Math.max(0, (filtered.size() - 1) / PAGE_SIZE);
        page = Math.max(0, Math.min(page, lastPage));
        int first = page * PAGE_SIZE;
        int end = Math.min(first + PAGE_SIZE, filtered.size());

        // Zadrzavamo originalno zaglavlje i sve postojece CSS klase.
        demoLessonsTable.getChildren().remove(1, demoLessonsTable.getChildren().size());
        historyCount.setText(countLabel(filtered.size()) + " zapisa");
        if (filtered.isEmpty()) {
            Label empty = new Label(loadFailed ? "Podaci nisu dostupni."
                    : invalidDates ? "Datum 'Od' ne može biti poslije datuma 'Do'."
                    : "Nema časova za odabrane filtere.");
            empty.getStyleClass().add("muted-copy");
            empty.setPadding(new javafx.geometry.Insets(15));
            demoLessonsTable.getChildren().add(empty);
            demoLessonsCount.setText("Nema zapisa");
        } else {
            filtered.subList(first, end).forEach(this::appendLessonRow);
            demoLessonsCount.setText("Prikaz " + (first + 1) + "–" + end + " od " + filtered.size());
        }

        pageLabel.setText(Integer.toString(page + 1));
        previousPageButton.setDisable(page == 0);
        nextPageButton.setDisable(page >= lastPage);
    }

    private void appendLessonRow(LessonEntry entry) {
        Lesson lesson = entry.lesson();
        GridPane row = new GridPane();
        row.getStyleClass().add("demo-table-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setHgap(10);
        row.setMinHeight(54);
        row.setPrefHeight(54);
        row.setPadding(new javafx.geometry.Insets(5, 15, 5, 15));
        // Isti raspored kolona kao u postojecem FXML zaglavlju.
        double[] widths = {12, 23, 11, 13, 10, 10, 11, 10};
        for (double width : widths) {
            ColumnConstraints constraint = new ColumnConstraints();
            constraint.setPercentWidth(width);
            row.getColumnConstraints().add(constraint);
        }

        addDemoCell(row, lesson.getLessonDate().format(DATE_FORMAT), 0);
        HBox candidate = new HBox(8);
        candidate.setAlignment(Pos.CENTER_LEFT);
        candidate.getStyleClass().add("demo-candidate-cell");
        StackPane avatar = new StackPane(new Label(initials(entry.candidateName())));
        avatar.getStyleClass().addAll("demo-avatar", "avatar-violet");
        Label candidateName = new Label(entry.candidateName());
        candidateName.getStyleClass().add("demo-cell-strong");
        candidateName.setTooltip(new Tooltip(entry.candidateName()));
        candidate.getChildren().addAll(avatar, candidateName);
        row.add(candidate, 1, 0);
        addDemoCell(row, entry.categoryCode(), 2);
        addDemoCell(row, typeLabel(entry), 3);
        addDemoCell(row, lesson.getLessonDate().format(TIME_FORMAT), 4);
        addDemoCell(row, durationLabel(lesson), 5);
        addDemoCell(row, textOrDash(lesson.getNotes()), 6);
        Label status = new Label(statusLabel(entry));
        status.getStyleClass().add(statusClass(entry));
        row.add(status, 7, 0);
        Tooltip.install(row, new Tooltip("Vozilo: " + textOrDash(lesson.getVehicle())
                + "\nNapomena: " + textOrDash(lesson.getNotes())));
        demoLessonsTable.getChildren().add(row);
    }

    private void addDemoCell(GridPane row, String value, int column) {
        Label label = new Label(value);
        label.setTooltip(new Tooltip(value));
        row.add(label, column, 0);
    }

    private void renderProgress() {
        // Broje se samo evidentirani casovi; ne pretpostavljamo zakonski fond obuke.
        Candidate candidate = activeCandidates.isEmpty() ? null : activeCandidates.get(0);
        if (nextLesson != null) {
            int candidateId = nextLesson.lesson().getCandidateId();
            candidate = activeCandidates.stream().filter(c -> c.getCandidateId() == candidateId)
                    .findFirst().orElse(candidate);
        }
        final Candidate selected = candidate;
        List<LessonEntry> own = selected == null ? List.of() : entries.stream()
                .filter(e -> e.lesson().getCandidateId() == selected.getCandidateId()
                        && !isStatus(e, LessonStatus.CANCELLED))
                .toList();
        long completed = own.stream().filter(e -> isStatus(e, LessonStatus.COMPLETED)).count();
        double ratio = own.isEmpty() ? 0 : (double) completed / own.size();
        progressCandidate.setText(selected == null ? "—" : InstructorLessonService.fullName(selected));
        progressCategory.setText("Sve evidentirane kategorije");
        progressValue.setText(completed + " / " + own.size() + " časova");
        progressText.setText(own.isEmpty() ? "Nema podataka" : Math.round(ratio * 100) + "% evidentiranih održano");
        progressFill.prefWidthProperty().unbind();
        progressFill.setMinWidth(0);
        progressFill.setMaxWidth(Double.MAX_VALUE);
        progressFill.prefWidthProperty().bind(progressTrack.widthProperty().multiply(ratio));
    }

    private void renderChart() {
        chartBars.getChildren().clear();
        LocalDate start = monday(LocalDate.now()).minusWeeks(3);
        List<Long> counts = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            LocalDate week = start.plusWeeks(i);
            counts.add(entries.stream().filter(e -> inWeek(e, week) && isStatus(e, LessonStatus.COMPLETED)).count());
        }
        long max = counts.stream().mapToLong(Long::longValue).max().orElse(0);
        for (int i = 0; i < counts.size(); i++) {
            long count = counts.get(i);
            double height = max == 0 ? 0 : 58.0 * count / max;
            Region bar = new Region();
            bar.getStyleClass().addAll("chart-bar", "chart-bar-medium");
            bar.setMinHeight(height);
            bar.setPrefHeight(height);
            bar.setMaxHeight(height);
            Label countText = new Label(countLabel(count));
            countText.getStyleClass().add("chart-label");
            Label weekText = new Label(start.plusWeeks(i).format(SHORT_DATE));
            weekText.getStyleClass().add("chart-label");
            VBox column = new VBox(4, countText, bar, weekText);
            column.setAlignment(Pos.BOTTOM_CENTER);
            chartBars.getChildren().add(column);
        }
    }

    private String initials(String name) {
        return java.util.Arrays.stream(name.trim().split("\\s+"))
                .filter(part -> !part.isBlank()).limit(2)
                .map(part -> part.substring(0, 1).toUpperCase(java.util.Locale.ROOT))
                .collect(java.util.stream.Collectors.joining());
    }

    private void playEntranceAnimation() {
        if (lessonsPage == null) return;
        List<Node> nodes = List.copyOf(lessonsPage.getChildren());
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            node.setOpacity(0);
            node.setTranslateY(16);
            FadeTransition fade = new FadeTransition(Duration.millis(280), node);
            fade.setToValue(1);
            fade.setInterpolator(Interpolator.EASE_OUT);
            TranslateTransition slide = new TranslateTransition(Duration.millis(280), node);
            slide.setToY(0);
            slide.setInterpolator(Interpolator.EASE_OUT);
            ParallelTransition entrance = new ParallelTransition(fade, slide);
            entrance.setDelay(Duration.millis(i * 50L));
            entrance.play();
        }
    }
}
