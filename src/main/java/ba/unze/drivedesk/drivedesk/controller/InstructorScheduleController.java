package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.LessonType;
import ba.unze.drivedesk.drivedesk.service.InstructorLessonService;
import ba.unze.drivedesk.drivedesk.service.InstructorLessonService.LessonEntry;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

/** Read-only weekly schedule using the existing, session-scoped DD44 service. */
public class InstructorScheduleController {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private final InstructorLessonService service = new InstructorLessonService();
    @FXML private Label countLabel, todayLabel, scheduledLabel, completedLabel, cancelledLabel,
            weekRangeLabel, footerLabel;
    @FXML private DatePicker dateFilter;
    @FXML private ComboBox<String> categoryFilter, statusFilter;
    @FXML private VBox tableRows;
    private LocalDate weekStart = LocalDate.now().with(DayOfWeek.MONDAY);
    private Runnable openLessons = () -> {};

    @FXML private void initialize() {
        categoryFilter.getSelectionModel().selectFirst();
        statusFilter.getSelectionModel().selectFirst();
        refresh();
    }

    public void setOpenLessons(Runnable action) { openLessons = action; }

    @FXML private void openLessons() { openLessons.run(); }

    @FXML private void openWeeklyReport() {
        WeeklyInstructorScheduleDialog.show(tableRows.getScene().getWindow(), weekStart);
    }

    @FXML private void applyFilters() {
        if (dateFilter.getValue() != null) weekStart = dateFilter.getValue().with(DayOfWeek.MONDAY);
        refresh();
    }

    @FXML private void clearFilters() {
        dateFilter.setValue(null);
        categoryFilter.getSelectionModel().selectFirst();
        statusFilter.getSelectionModel().selectFirst();
        refresh();
    }

    @FXML private void previousWeek() { shiftWeek(-1); }
    @FXML private void nextWeek() { shiftWeek(1); }
    private void shiftWeek(int weeks) {
        weekStart = weekStart.plusWeeks(weeks);
        dateFilter.setValue(null);
        refresh();
    }
    @FXML private void goToToday() {
        dateFilter.setValue(LocalDate.now());
        weekStart = LocalDate.now().with(DayOfWeek.MONDAY);
        refresh();
    }

    private void refresh() {
        weekRangeLabel.setText(weekStart.format(DATE) + " – " + weekStart.plusDays(6).format(DATE));
        tableRows.getChildren().clear();
        try {
            List<LessonEntry> all = service.loadOverview().lessons().stream()
                    .filter(e -> e.lesson().getLessonDate() != null).toList();
            List<LessonEntry> week = all.stream().filter(e -> {
                LocalDate date = e.lesson().getLessonDate().toLocalDate();
                return !date.isBefore(weekStart) && !date.isAfter(weekStart.plusDays(6));
            }).toList();
            List<LessonEntry> visible = week.stream()
                    .filter(e -> dateFilter.getValue() == null
                            || e.lesson().getLessonDate().toLocalDate().equals(dateFilter.getValue()))
                    .filter(e -> categoryFilter.getSelectionModel().getSelectedIndex() <= 0
                            || categoryFilter.getValue().equals(e.categoryCode()))
                    .filter(e -> statusFilter.getSelectionModel().getSelectedIndex() <= 0
                            || statusFilter.getValue().equals(status(e.lesson().getLessonStatus())))
                    .sorted(Comparator.comparing(e -> e.lesson().getLessonDate())).toList();
            todayLabel.setText(Long.toString(all.stream().filter(e ->
                    e.lesson().getLessonDate().toLocalDate().equals(LocalDate.now())).count()));
            scheduledLabel.setText(count(week, LessonStatus.SCHEDULED));
            completedLabel.setText(count(week, LessonStatus.COMPLETED));
            cancelledLabel.setText(count(week, LessonStatus.CANCELLED));
            countLabel.setText("(" + visible.size() + " časova)");
            footerLabel.setText("Prikazano " + visible.size() + " od " + week.size() + " časova u sedmici");
            if (visible.isEmpty()) setEmpty("Nema časova za odabrani period i filtere.");
            else visible.forEach(e -> tableRows.getChildren().add(row(e)));
        } catch (RuntimeException ex) {
            todayLabel.setText("—"); scheduledLabel.setText("—");
            completedLabel.setText("—"); cancelledLabel.setText("—");
            countLabel.setText("(—)");
            footerLabel.setText("Podaci nisu učitani.");
            setEmpty("Raspored nije učitan. Provjerite vezu s bazom.");
        }
    }
    private void setEmpty(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("table-empty-title");
        label.setWrapText(true);
        VBox holder = new VBox(label);
        holder.getStyleClass().add("schedule-empty-box");
        holder.setAlignment(Pos.CENTER);
        tableRows.getChildren().setAll(holder);
    }
    private GridPane row(LessonEntry entry) {
        Lesson l = entry.lesson();
        GridPane row = new GridPane();
        row.setHgap(10);
        row.getStyleClass().add("schedule-data-row");
        for (double width : new double[]{12,13,22,12,13,14,14}) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(width);
            row.getColumnConstraints().add(column);
        }
        String duration = l.getDurationMinutes() == null ? "—" : l.getDurationMinutes() + " min";
        String[] cells = {l.getLessonDate().format(DATE), l.getLessonDate().format(TIME),
                entry.candidateName(), entry.categoryCode(), duration, status(l.getLessonStatus()),
                l.getLessonType() == null ? "—" : l.getLessonType() == LessonType.THEORY ? "Teorija" : "Vožnja"};
        for (int i = 0; i < cells.length; i++) {
            Label label = new Label(cells[i]);
            label.setWrapText(true);
            row.add(label, i, 0);
        }
        return row;
    }
    private static String count(List<LessonEntry> lessons, LessonStatus status) {
        return Long.toString(lessons.stream().filter(e -> e.lesson().getLessonStatus() == status).count());
    }
    private static String status(LessonStatus status) {
        return status == null ? "—" : switch (status) {
            case SCHEDULED -> "Zakazan";
            case COMPLETED -> "Završen";
            case CANCELLED -> "Otkazan";
        };
    }
}
