package ba.unze.drivedesk.drivedesk.controller;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import ba.unze.drivedesk.drivedesk.dao.LessonDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLLessonDAO;
import ba.unze.drivedesk.drivedesk.database.DatabaseConnection;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.LessonType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
public class CasoviController {
    private static final String[] DAY_NAMES = {"Ponedjeljak", "Utorak", "Srijeda", "Četvrtak", "Petak", "Subota", "Nedjelja"};
    private static final String[] MONTH_NAMES = {"januar", "februar", "mart", "april", "maj", "juni",
            "juli", "august", "septembar", "oktobar", "novembar", "decembar"};
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    @FXML private VBox pageContent;
    @FXML private HBox weekDays;
    @FXML private StackPane lessonOverlay;
    @FXML private VBox lessonDrawer;
    @FXML private Label selectedDateLabel;
    @FXML private Label todayCountLabel;
    @FXML private Label pageInfoLabel;
    @FXML private Label emptyTitleLabel;
    @FXML private Label emptyDescriptionLabel;
    @FXML private VBox lessonsList;
    @FXML private VBox emptyState;
    @FXML private Label scheduledLabel;
    @FXML private Label inProgressLabel;
    @FXML private Label doneLabel;
    @FXML private Label cancelledLabel;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> instructorFilter;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private ComboBox<String> statusFilter;
    @FXML private Button tabAll;
    @FXML private Button tabTheory;
    @FXML private Button tabDriving;
    @FXML private Button tabMoto;
    private final List<Lesson> lessons = new ArrayList<>();

    private final LessonDAO lessonDAO = new MySQLLessonDAO();
    private final Map<String, Integer> candidateOptionIds = new HashMap<>();
    private final Map<String, Integer> instructorOptionIds = new HashMap<>();
    private final Map<Integer, String> candidateNames = new HashMap<>();
    private final Map<Integer, String> instructorNames = new HashMap<>();
    private final Map<Integer, String> categoryCodes = new HashMap<>();
    private final Map<Integer, Integer> candidateInstructorIds = new HashMap<>();
    private LocalDate selectedDate = LocalDate.now();
    private String selectedType = "Svi časovi";

    @FXML
    private void initialize() {
        loadLessonsFromDatabase();

        for (int index = 0; index < weekDays.getChildren().size(); index++) {
            final int dayIndex = index;

            VBox day = (VBox) weekDays.getChildren().get(index);

            day.setOnMouseClicked(event ->
                    selectDate(selectedDate.with(DayOfWeek.MONDAY).plusDays(dayIndex))
            );
        }

        selectDate(selectedDate);
        setActiveTab(tabAll);
        playEntranceAnimation();
    }

    private void playEntranceAnimation() {
        if (pageContent == null) return;
        List<Node> children = pageContent.getChildren().stream().toList();
        for (int index = 0; index < children.size(); index++) {
            Node node = children.get(index);
            node.setOpacity(0);
            node.setTranslateY(10);
            FadeTransition fade = new FadeTransition(Duration.millis(280), node);
            fade.setFromValue(0);
            fade.setToValue(1);
            fade.setInterpolator(Interpolator.EASE_OUT);
            TranslateTransition rise = new TranslateTransition(Duration.millis(280), node);
            rise.setFromY(10);
            rise.setToY(0);
            rise.setInterpolator(Interpolator.EASE_OUT);
            ParallelTransition entrance = new ParallelTransition(fade, rise);
            entrance.setDelay(Duration.millis(index * 55L));
            entrance.play();
        }
    }

    @FXML private void previousDay() { selectDate(selectedDate.minusDays(1)); }
    @FXML private void nextDay() { selectDate(selectedDate.plusDays(1)); }
    @FXML private void goToToday() { selectDate(LocalDate.now()); }
    @FXML private void selectAllLessons() { chooseType("Svi časovi", tabAll); }
    @FXML private void selectTheoryLessons() { chooseType("Teorija", tabTheory); }
    @FXML private void selectDrivingLessons() { chooseType("Vožnja", tabDriving); }
    @FXML private void selectMotorLessons() { chooseType("Motoristika", tabMoto); }
    private void loadLessonsFromDatabase() {
        try {
            lessons.clear();

            candidateNames.clear();
            instructorNames.clear();
            categoryCodes.clear();

            loadCandidates();
            loadInstructors();
            loadCategories();

            List<ba.unze.drivedesk.drivedesk.model.Lesson> databaseLessons =
                    lessonDAO.findAll();

            for (ba.unze.drivedesk.drivedesk.model.Lesson databaseLesson
                    : databaseLessons) {

                LocalDateTime dateTime = databaseLesson.getLessonDate();

                String candidateName = candidateNames.getOrDefault(
                        databaseLesson.getCandidateId(),
                        "Nepoznat kandidat"
                );

                String instructorName = instructorNames.getOrDefault(
                        databaseLesson.getInstructorId(),
                        "Nepoznat instruktor"
                );

                String categoryCode = categoryCodes.getOrDefault(
                        databaseLesson.getCategoryId(),
                        "—"
                );

                String type = switch (databaseLesson.getLessonType()) {
                    case THEORY -> "Teorija";
                    case PRACTICAL -> "Vožnja";
                };

                String status = switch (databaseLesson.getLessonStatus()) {
                    case SCHEDULED -> "Zakazan";
                    case COMPLETED -> "Održan";
                    case CANCELLED -> "Otkazan";
                };

                Lesson lesson = new Lesson(
                        dateTime.toLocalDate(),
                        dateTime.toLocalTime().format(TIME_FORMAT),
                        "—",
                        candidateName,
                        instructorName,
                        type,
                        categoryCode,
                        "—",
                        status
                );
                lesson.lessonId = databaseLesson.getLessonId();
                lesson.candidateId = databaseLesson.getCandidateId();
                lesson.instructorId = databaseLesson.getInstructorId();
                lesson.categoryId = databaseLesson.getCategoryId();
                lessons.add(lesson);
            }

            populateFilters();

        } catch (Exception e) {
            showDatabaseError(e);
        }

    }
    private void loadCandidates() {
        candidateOptionIds.clear();
        candidateInstructorIds.clear();
        List<Candidate> candidates =
                new ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO().findAll();

        for (Candidate candidate : candidates) {
            String fullName = candidate.getFirstName() + " " + candidate.getLastName();
            String option = fullName + " (ID: " + candidate.getCandidateId() + ")";
            candidateOptionIds.put(option, candidate.getCandidateId());
            candidateNames.put(candidate.getCandidateId(), fullName);
            candidateInstructorIds.put(
                    candidate.getCandidateId(),
                    candidate.getInstructorId()
            );
        }
    }

    private void loadInstructors() {
        instructorOptionIds.clear();
        List<Instructor> instructors =
                new ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO().findAll();

        for (Instructor instructor : instructors) {
            String fullName = instructor.getFirstName() + " "
                    + instructor.getLastName();
            String option = fullName + " (ID: " + instructor.getInstructorId() + ")";
            instructorOptionIds.put(option, instructor.getInstructorId());
            instructorNames.put(instructor.getInstructorId(), fullName);
        }
    }

    private void loadCategories() {

        String sql = """
            SELECT category_id, category_code
            FROM categories
            ORDER BY category_code
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                categoryCodes.put(
                        resultSet.getInt("category_id"),
                        resultSet.getString("category_code")
                );
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Greška prilikom učitavanja kategorija.", e
            );
        }
    }
    private void populateFilters() {
        instructorFilter.getItems().setAll("Svi instruktori");
        instructorFilter.getItems().addAll(
                instructorNames.values().stream()
                        .distinct()
                        .sorted()
                        .toList()
        );

        categoryFilter.getItems().setAll("Sve");
        categoryFilter.getItems().addAll(
                categoryCodes.values().stream()
                        .distinct()
                        .sorted()
                        .toList()
        );

        instructorFilter.setValue("Svi instruktori");
        categoryFilter.setValue("Sve");
        statusFilter.setValue("Svi statusi");
    }

    private void showDatabaseError(Exception e) {
        e.printStackTrace();

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Greška baze podataka");
        alert.setHeaderText("Nije moguće učitati časove.");
        alert.setContentText(
                "Provjerite konekciju s bazom podataka i pokušajte ponovo."
        );
        alert.showAndWait();
    }
    private void chooseType(String type, Button activeTab) {
        selectedType = type;
        setActiveTab(activeTab);
        renderLessons();
    }

    private void setActiveTab(Button active) {
        for (Button tab : List.of(tabAll, tabTheory, tabDriving, tabMoto)) {
            tab.getStyleClass().remove("tab-active");
        }
        if (!active.getStyleClass().contains("tab-active")) active.getStyleClass().add("tab-active");
    }

    // Termin iz dashboard pretrage otvara isti datum i postojeci filter.
    void showDashboardDay(LocalDate date, String candidateName) {
        searchField.setText(candidateName);
        selectDate(date);
    }

    private void selectDate(LocalDate date) {
        selectedDate = date;
        selectedDateLabel.setText(date.getDayOfMonth() + ". " + MONTH_NAMES[date.getMonthValue() - 1] + " " + date.getYear() + ".");
        updateWeek();
        renderLessons();
    }

    private void updateWeek() {
        LocalDate monday = selectedDate.with(DayOfWeek.MONDAY);
        for (int index = 0; index < weekDays.getChildren().size(); index++) {
            VBox chip = (VBox) weekDays.getChildren().get(index);
            LocalDate date = monday.plusDays(index);
            chip.setUserData(date);
            ((Label) chip.getChildren().get(0)).setText(DAY_NAMES[index]);
            ((Label) chip.getChildren().get(1)).setText(Integer.toString(date.getDayOfMonth()));
            long count = lessons.stream().filter(lesson -> lesson.date.equals(date)).count();
            ((Label) chip.getChildren().get(2)).setText(count + (count == 1 ? " čas" : " časova"));
            chip.getStyleClass().remove("day-active");
            if (date.equals(selectedDate)) chip.getStyleClass().add("day-active");
        }
    }

    @FXML private void applyFilters() { renderLessons(); }

    @FXML private void clearFilters() {
        searchField.clear();
        instructorFilter.setValue("Svi instruktori");
        categoryFilter.setValue("Sve");
        statusFilter.setValue("Svi statusi");
        renderLessons();
    }

    private void renderLessons() {
        List<Lesson> visible = lessons.stream()
                .filter(lesson -> lesson.date.equals(selectedDate))
                .filter(lesson -> selectedType.equals("Svi časovi") || lesson.type.equals(selectedType))
                .filter(this::matchesFilters)
                .sorted(Comparator.comparing(lesson -> lesson.time))
                .toList();
        if (visible.isEmpty()) {
            if (!lessonsList.getChildren().contains(emptyState)) {
                lessonsList.getChildren().setAll(emptyState);
            }
            emptyState.setVisible(true);
            emptyState.setManaged(true);
            boolean hasDayLessons = lessons.stream().anyMatch(lesson -> lesson.date.equals(selectedDate));
            emptyTitleLabel.setText(hasDayLessons ? "Nema časova za odabrane filtere" : "Nema zakazanih časova");
            emptyDescriptionLabel.setText(hasDayLessons
                    ? "Promijenite filtere ili odaberite drugi tip časa."
                    : "Za odabrani dan trenutno nema podataka za prikaz.");
        } else {
            lessonsList.getChildren().setAll(visible.stream().map(this::createLessonRow).toList());
        }
        pageInfoLabel.setText("Prikazano " + visible.size() + " od " + visible.size() + " časova");
        updateDailySummary();
        updateWeek();
    }

    private boolean matchesFilters(Lesson lesson) {
        String search = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(Locale.ROOT);
        String instructor = instructorFilter.getValue();
        String category = categoryFilter.getValue();
        String status = statusFilter.getValue();
        boolean textMatch = search.isEmpty() || (lesson.candidate + " " + lesson.instructor + " " + lesson.vehicle)
                .toLowerCase(Locale.ROOT).contains(search);
        return textMatch
                && (instructor == null || instructor.equals("Svi instruktori") || lesson.instructor.equals(instructor))
                && (category == null || category.equals("Sve") || lesson.category.equals(category))
                && (status == null || status.equals("Svi statusi") || lesson.status.equals(status));
    }

    private GridPane createLessonRow(Lesson lesson) {
        GridPane row = new GridPane();
        row.getStyleClass().add("table-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setHgap(0);
        double[] widths = {12, 12, 12, 12, 12, 12, 12, 16};
        for (double width : widths) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(width);
            column.setMinWidth(0);
            row.getColumnConstraints().add(column);
        }
        VBox time = new VBox(2, label(lesson.time, "cell-name"));

        if (!lesson.duration.equals("—")) {
            time.getChildren().add(label(lesson.duration + " min", "cell-muted"));
        }
        time.setAlignment(Pos.CENTER);
        addCell(row, time, 0, Pos.CENTER);
        addCell(row, label(lesson.candidate, "cell-name"), 1, Pos.CENTER);
        addCell(row, label(lesson.instructor, "cell-text"), 2, Pos.CENTER);
        Label type = label(lesson.type, "pill, lesson-type");
        if (lesson.type.equals("Teorija")) type.getStyleClass().add("pill-purple");
        else if (lesson.type.equals("Motoristika")) type.getStyleClass().add("pill-orange");
        else type.getStyleClass().add("pill-blue");
        addCell(row, type, 3, Pos.CENTER);
        addCell(row, label(lesson.category, "category-chip"), 4, Pos.CENTER);
        addCell(row, label(lesson.vehicle, "cell-text"), 5, Pos.CENTER);
        Label status = label(lesson.status, "pill");
        status.getStyleClass().add(statusClass(lesson.status));
        addCell(row, status, 6, Pos.CENTER);

        HBox actions = new HBox(4);
        actions.setAlignment(Pos.CENTER);
        Button details = new Button("Detalji");
        details.getStyleClass().addAll("row-action-button", "details-action");
        details.setOnAction(event -> openLessonDetails(lesson));
        Button edit = new Button("Uredi");
        edit.getStyleClass().addAll("row-action-button", "edit-action");
        edit.setOnAction(event -> openLessonDialog(lesson));
        Button delete = new Button("Obriši");
        delete.getStyleClass().addAll("row-action-button", "delete-action");
        delete.setOnAction(event -> confirmDeleteLesson(lesson));
        actions.getChildren().addAll(details, edit, delete);
        addCell(row, actions, 7, Pos.CENTER_RIGHT);
        return row;
    }

    private void addCell(GridPane row, Node content, int column, Pos alignment) {
        StackPane cell = new StackPane(content);
        cell.setAlignment(alignment);
        GridPane.setColumnIndex(cell, column);
        GridPane.setRowIndex(cell, 0);
        GridPane.setHgrow(cell, Priority.ALWAYS);
        row.getChildren().add(cell);
    }

    private Label label(String text, String styleClass) {
        Label label = new Label(text);
        label.getStyleClass().addAll(styleClass.split(", "));
        return label;
    }

    private String statusClass(String status) {
        return switch (status) {
            case "Održan" -> "pill-green";
            case "U toku" -> "pill-blue";
            case "Otkazan" -> "pill-red";
            default -> "pill-orange";
        };
    }

    private void updateDailySummary() {
        List<Lesson> daily = lessons.stream().filter(lesson -> lesson.date.equals(selectedDate)).toList();
        long scheduled = daily.stream().filter(lesson -> lesson.status.equals("Zakazan")).count();
        long inProgress = daily.stream().filter(lesson -> lesson.status.equals("U toku")).count();
        long done = daily.stream().filter(lesson -> lesson.status.equals("Održan")).count();
        long cancelled = daily.stream().filter(lesson -> lesson.status.equals("Otkazan")).count();
        scheduledLabel.setText(Long.toString(scheduled));
        inProgressLabel.setText(Long.toString(inProgress));
        doneLabel.setText(Long.toString(done));
        cancelledLabel.setText(Long.toString(cancelled));
        long todayCount = daily.stream().filter(lesson -> !lesson.status.equals("Otkazan")).count();
        todayCountLabel.setText(todayCount + (todayCount == 1 ? " čas" : " časova"));
    }

    @FXML
    private void openNewLessonDialog() { openLessonDialog(null); }

    private void openLessonDetails(Lesson lesson) { openLessonDialog(lesson, true); }

    private void openLessonDialog(Lesson existing) {
        openLessonDialog(existing, false);
    }

    private void openLessonDialog(Lesson existing, boolean readOnly) {
        final boolean creating = existing == null;
        final Lesson target = creating ? new Lesson() : existing;
        DatePicker date = new DatePicker(creating ? selectedDate : target.date);
        TextField time = new TextField(creating ? "09:00" : target.time);
        ComboBox<String> candidate = new ComboBox<>();
        candidate.setPromptText("Odaberite kandidata");
        candidate.getItems().setAll(candidateOptionIds.keySet());

        ComboBox<String> instructor = new ComboBox<>();
        instructor.setPromptText("Odaberite instruktora");

        ComboBox<String> type = options(
                "Odaberite tip časa",
                "Vožnja",
                "Teorija"
        );

        ComboBox<String> category = new ComboBox<>();
        category.setPromptText("Kategorija");

        ComboBox<String> vehicle = options(
                "Nije evidentirano",
                "Nije evidentirano"
        );
        ComboBox<String> duration = options(
                "Nije evidentirano",
                "Nije evidentirano"
        );

        vehicle.setValue("Nije evidentirano");
        duration.setValue("Nije evidentirano");
        vehicle.setDisable(true);
        duration.setDisable(true);

        Map<String, Integer> selectedCategoryIds = new HashMap<>();

        candidate.setOnAction(event -> {
            String selectedCandidate = candidate.getValue();

            instructor.getItems().clear();
            category.getItems().clear();
            selectedCategoryIds.clear();

            if (selectedCandidate == null) {
                return;
            }

            Integer candidateId = candidateOptionIds.get(selectedCandidate);

            if (candidateId == null) {
                return;
            }

            Integer assignedInstructorId =
                    candidateInstructorIds.get(candidateId);

            if (assignedInstructorId == null) {
                return;
            }

            String instructorName = instructorNames.get(assignedInstructorId);

            if (instructorName == null) {
                return;
            }

            String instructorOption =
                    instructorName + " (ID: " + assignedInstructorId + ")";

            instructorOptionIds.put(instructorOption, assignedInstructorId);
            instructor.getItems().setAll(instructorOption);
            instructor.setValue(instructorOption);

            Map<String, Integer> categories =
                    loadCandidateCategories(candidateId);

            selectedCategoryIds.putAll(categories);
            category.getItems().setAll(categories.keySet());

            if (!categories.isEmpty()) {
                category.setValue(categories.keySet().iterator().next());
            }
        });
        if (creating) {
            if (!candidate.getItems().isEmpty()) {
                candidate.setValue(candidate.getItems().get(0));
            }if (candidate.getOnAction() != null) {
                candidate.getOnAction().handle(new javafx.event.ActionEvent());
            }

            type.setValue("Vožnja");
        } else {
            String candidateOption = candidateOptionIds.entrySet().stream()
                    .filter(entry -> entry.getValue() == existing.candidateId)
                    .map(Map.Entry::getKey)
                    .findFirst()
                    .orElse(null);

            candidate.setValue(candidateOption);

            String instructorOption = instructorOptionIds.entrySet().stream()
                    .filter(entry -> entry.getValue() == existing.instructorId)
                    .map(Map.Entry::getKey)
                    .findFirst()
                    .orElse(null);

            if (instructorOption != null) {
                instructor.getItems().setAll(instructorOption);
                instructor.setValue(instructorOption);
            }

            Map<String, Integer> categories =
                    loadCandidateCategories(existing.candidateId);

            selectedCategoryIds.putAll(categories);
            category.getItems().setAll(categories.keySet());

            category.setValue(categoryCodes.get(existing.categoryId));

            type.setValue(existing.type);
        }

        time.setPromptText("npr. 09:30");
        date.setMaxWidth(Double.MAX_VALUE);
        time.getStyleClass().add("form-field");
        date.getStyleClass().add("form-date");
        for (ComboBox<String> combo : List.of(candidate, instructor, type, category, vehicle, duration)) {
            combo.getStyleClass().add("form-combo");
            combo.setMaxWidth(Double.MAX_VALUE);
        }
        if (readOnly) {
            date.setDisable(true);
            time.setDisable(true);
            candidate.setDisable(true);
            instructor.setDisable(true);
            type.setDisable(true);
            category.setDisable(true);
            vehicle.setDisable(true);
            duration.setDisable(true);
        }

        VBox form = new VBox(11);
        form.getStyleClass().add("lesson-form-body");
        form.getChildren().addAll(
                createLessonSection("Termin i učesnici", "M4 4h16v16H4z M8 2v4m8-4v4M4 9h16", 
                        formGrid(new String[]{"Datum *", "Vrijeme *", "Kandidat *", "Instruktor *"},
                                new Node[]{date, time, candidate, instructor})),
                createLessonSection("Detalji časa", "M12 3 2 8l10 5 10-5-10-5zm-7 8v5l7 4 7-4v-5",
                        formGrid(new String[]{
                                        "Tip časa *",
                                        "Kategorija *",
                                        "Vozilo (nije evidentirano)",
                                        "Trajanje (nije evidentirano)"
                                },
                                new Node[]{type, category, vehicle, duration})));

        HBox header = new HBox(11);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("drawer-header");
        StackPane icon = new StackPane();
        icon.getStyleClass().add("drawer-header-icon");
        SVGPath calendar = new SVGPath();
        calendar.setContent("M4 3v3m12-3v3M3 8h14M4 5h12a1 1 0 011 1v10a1 1 0 01-1 1H4a1 1 0 01-1-1V6a1 1 0 011-1zm3 6h2m3 0h2");
        calendar.getStyleClass().add("drawer-header-svg");
        icon.getChildren().add(calendar);
        VBox title = new VBox(3,
                new Label(readOnly ? "Detalji časa" : creating ? "Zakazivanje časa" : "Uređivanje časa"),
                new Label(readOnly ? "Pregled termina, kandidata i detalja obuke" : "Unesite termin, kandidata i detalje obuke"));
        title.getChildren().get(0).getStyleClass().add("drawer-title");
        title.getChildren().get(1).getStyleClass().add("drawer-subtitle");
        HBox.setHgrow(title, Priority.ALWAYS);
        Button close = new Button("×");
        close.getStyleClass().add("drawer-close-button");
        close.setOnAction(event -> closeLessonDialog());
        header.getChildren().addAll(icon, title, close);

        ScrollPane scrollPane = new ScrollPane(form);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.getStyleClass().add("candidate-form-scroll");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        HBox footer = new HBox(9);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.getStyleClass().add("drawer-footer");
        Button cancel = new Button(readOnly ? "Zatvori" : "Odustani");
        cancel.getStyleClass().add("secondary-button");
        cancel.setOnAction(event -> closeLessonDialog());
        Button save = new Button(creating ? "＋  Sačuvaj čas" : "＋  Sačuvaj promjene");
        save.getStyleClass().add("primary-button");
        save.setVisible(!readOnly);
        save.setManaged(!readOnly);
        save.setOnAction(event -> {

            String selectedCandidate = candidate.getValue();
            String selectedInstructor = instructor.getValue();
            String selectedLessonType = type.getValue();
            String selectedCategory = category.getValue();

            if (date.getValue() == null
                    || selectedCandidate == null
                    || selectedInstructor == null
                    || selectedLessonType == null
                    || selectedCategory == null
                    || !isValidTime(time.getText())) {

                showValidationMessage();
                return;
            }

            Integer candidateId = candidateOptionIds.get(selectedCandidate);
            Integer instructorId = instructorOptionIds.get(selectedInstructor);
            Integer categoryId = selectedCategoryIds.get(selectedCategory);

            if (candidateId == null || instructorId == null || categoryId == null) {
                showValidationMessage();
                return;
            }

            Integer assignedInstructorId = candidateInstructorIds.get(candidateId);

            if (assignedInstructorId == null
                    || !assignedInstructorId.equals(instructorId)) {

                showValidationMessage();
                return;
            }

            try {
                LocalTime selectedTime =
                        LocalTime.parse(time.getText().trim(), TIME_FORMAT);

                LocalDateTime lessonDateTime =
                        LocalDateTime.of(date.getValue(), selectedTime);

                LessonStatus lessonStatus =
                        toLessonStatus(target.status == null
                                ? "Zakazan"
                                : target.status);

                ba.unze.drivedesk.drivedesk.model.Lesson databaseLesson =
                        new ba.unze.drivedesk.drivedesk.model.Lesson(
                                target.lessonId,
                                candidateId,
                                instructorId,
                                categoryId,
                                lessonDateTime,
                                toLessonType(selectedLessonType),
                                lessonStatus
                        );

                if (creating) {
                    lessonDAO.insert(databaseLesson);
                } else {
                    boolean updated = lessonDAO.update(databaseLesson);

                    if (!updated) {
                        showOperationError(
                                "Čas nije moguće urediti.",
                                null
                        );
                        return;
                    }
                }

                target.date = date.getValue();
                target.time = selectedTime.format(TIME_FORMAT);
                target.candidate = candidateNames.get(candidateId);
                target.instructor = instructorNames.get(instructorId);
                target.type = selectedLessonType;
                target.category = selectedCategory;
                target.vehicle = "—";
                target.duration = "—";
                target.status = switch (lessonStatus) {
                    case SCHEDULED -> "Zakazan";
                    case COMPLETED -> "Održan";
                    case CANCELLED -> "Otkazan";
                };

                closeLessonDialog();

                loadLessonsFromDatabase();
                selectDate(target.date);

            } catch (Exception e) {
                showOperationError(
                        "Došlo je do greške prilikom spremanja časa.",
                        e
                );
            }
        });
        footer.getChildren().addAll(cancel, save);

        lessonDrawer.getChildren().setAll(header, scrollPane, footer);
        lessonOverlay.setManaged(true);
        lessonOverlay.setVisible(true);
        lessonOverlay.setOpacity(0);
        lessonDrawer.setTranslateX(36);
        FadeTransition fade = new FadeTransition(Duration.millis(190), lessonOverlay);
        fade.setFromValue(0); fade.setToValue(1); fade.setInterpolator(Interpolator.EASE_OUT);
        TranslateTransition slide = new TranslateTransition(Duration.millis(260), lessonDrawer);
        slide.setFromX(36); slide.setToX(0); slide.setInterpolator(Interpolator.SPLINE(0.16, 1.0, 0.30, 1.0));
        new ParallelTransition(fade, slide).play();
    }

    private void confirmDeleteLesson(Lesson lesson) {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Potvrda brisanja");
        confirmation.setHeaderText(null);
        confirmation.setGraphic(null);
        confirmation.getDialogPane().getStyleClass().add("candidate-delete-dialog");
        confirmation.getDialogPane().getStylesheets().add(getClass().getResource(
                "/ba/unze/drivedesk/drivedesk/css/casovi.css").toExternalForm());
        ButtonType cancel = new ButtonType("Odustani", ButtonBar.ButtonData.CANCEL_CLOSE);
        ButtonType delete = new ButtonType("Da, obriši", ButtonBar.ButtonData.OK_DONE);
        confirmation.getButtonTypes().setAll(cancel, delete);
        ((Button) confirmation.getDialogPane().lookupButton(cancel)).getStyleClass().add("delete-dialog-cancel");
        ((Button) confirmation.getDialogPane().lookupButton(delete)).getStyleClass().add("delete-dialog-confirm");
        StackPane icon = new StackPane();
        icon.getStyleClass().add("delete-dialog-icon");
        SVGPath trash = new SVGPath();
        trash.setContent("M3 6h18M8 6V4h8v2m-9 0 1 14h8l1-14M10 10v6m4-6v6");
        trash.getStyleClass().add("delete-dialog-svg");
        icon.getChildren().add(trash);
        Label question = new Label("Da li ste sigurni da želite obrisati čas za " + lesson.candidate + "?");
        question.getStyleClass().add("delete-dialog-question");
        VBox content = new VBox(12, icon, question);
        content.getStyleClass().add("delete-dialog-content");
        confirmation.getDialogPane().setContent(content);
        confirmation.getDialogPane().setMinWidth(390);
        confirmation.showAndWait().filter(delete::equals).ifPresent(result -> {
            try {
                boolean deleted = lessonDAO.deleteById(lesson.lessonId);

                if (!deleted) {
                    showOperationError(
                            "Čas nije pronađen ili nije obrisan.",
                            null
                    );
                    return;
                }

                loadLessonsFromDatabase();
                selectDate(selectedDate);

            } catch (Exception e) {
                showOperationError(
                        "Došlo je do greške prilikom brisanja časa.",
                        e
                );
            }
        });
    }

    @FXML
    private void closeLessonDialog() {
        if (lessonOverlay == null || !lessonOverlay.isVisible()) return;
        FadeTransition fade = new FadeTransition(Duration.millis(150), lessonOverlay);
        fade.setFromValue(lessonOverlay.getOpacity()); fade.setToValue(0);
        TranslateTransition slide = new TranslateTransition(Duration.millis(170), lessonDrawer);
        slide.setToX(36); slide.setInterpolator(Interpolator.EASE_IN);
        ParallelTransition close = new ParallelTransition(fade, slide);
        close.setOnFinished(event -> {
            lessonOverlay.setVisible(false);
            lessonOverlay.setManaged(false);
            lessonDrawer.setTranslateX(0);
        });
        close.play();
    }

    private VBox createLessonSection(String title, String iconPath, GridPane fields) {
        HBox heading = new HBox(8);
        heading.setAlignment(Pos.CENTER_LEFT);
        StackPane icon = new StackPane();
        icon.getStyleClass().add("section-icon-badge");
        SVGPath glyph = new SVGPath(); glyph.setContent(iconPath); glyph.getStyleClass().add("section-icon-svg");
        icon.getChildren().add(glyph);
        Label titleLabel = new Label(title); titleLabel.getStyleClass().add("section-title");
        heading.getChildren().addAll(icon, titleLabel);
        VBox section = new VBox(8, heading, fields);
        section.getStyleClass().add("form-section");
        return section;
    }

    private GridPane formGrid(String[] labels, Node[] fields) {
        GridPane grid = new GridPane();
        grid.setHgap(9); grid.setVgap(7);
        ColumnConstraints first = new ColumnConstraints(); first.setPercentWidth(50); first.setHgrow(Priority.ALWAYS);
        ColumnConstraints second = new ColumnConstraints(); second.setPercentWidth(50); second.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(first, second);
        for (int index = 0; index < fields.length; index++) {
            addFormField(grid, labels[index], fields[index], index / 2, index % 2);
        }
        return grid;
    }

    private ComboBox<String> options(String prompt, String... values) {
        ComboBox<String> combo = new ComboBox<>();
        combo.setPromptText(prompt);
        combo.getItems().addAll(values);
        return combo;
    }

    private void addFormField(GridPane grid, String title, Node field, int row, int column) {
        Label label = new Label(title);
        label.getStyleClass().add("field-label");
        VBox wrapper = new VBox(4, label, field);
        GridPane.setColumnIndex(wrapper, column);
        GridPane.setRowIndex(wrapper, row);
        GridPane.setHgrow(wrapper, Priority.ALWAYS);
        grid.getChildren().add(wrapper);
    }

    private boolean isValidTime(String value) {
        try { LocalTime.parse(value == null ? "" : value.trim(), TIME_FORMAT); return true; }
        catch (RuntimeException ignored) { return false; }
    }

    private void showValidationMessage() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Provjerite podatke");
        alert.setHeaderText("Nedostaju ili nisu ispravni podaci");
        alert.setContentText("Odaberite datum, kandidata, instruktora i tip časa te unesite vrijeme u formatu HH:mm.");
        alert.setGraphic(null);
        alert.getDialogPane().getStylesheets().add(getClass().getResource(
                "/ba/unze/drivedesk/drivedesk/css/casovi.css").toExternalForm());
        alert.getDialogPane().getStyleClass().add("lesson-alert");
        alert.showAndWait();
    }

    private Map<String, Integer> loadCandidateCategories(int candidateId) {
        Map<String, Integer> result = new java.util.LinkedHashMap<>();

        String sql = """
        SELECT c.category_id, c.category_code
        FROM candidate_categories cc
        JOIN categories c ON c.category_id = cc.category_id
        WHERE cc.candidate_id = ?
        ORDER BY c.category_code
        """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, candidateId);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    result.put(
                            rs.getString("category_code"),
                            rs.getInt("category_id")
                    );
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Greška prilikom učitavanja kategorija kandidata.", e
            );
        }

        return result;
    }

    private LessonType toLessonType(String type) {
        return switch (type) {
            case "Teorija" -> LessonType.THEORY;
            case "Vožnja" -> LessonType.PRACTICAL;
            default -> throw new IllegalArgumentException(
                    "Nepoznat tip časa: " + type
            );
        };
    }

    private LessonStatus toLessonStatus(String status) {
        return switch (status) {
            case "Zakazan" -> LessonStatus.SCHEDULED;
            case "Održan" -> LessonStatus.COMPLETED;
            case "Otkazan" -> LessonStatus.CANCELLED;
            default -> throw new IllegalArgumentException(
                    "Nepoznat status časa: " + status
            );
        };
    }

    private static final class Lesson {
        private LocalDate date;
        private String time;
        private String duration;
        private String candidate;
        private String instructor;
        private String type;
        private String category;
        private String vehicle;
        private String status = "Zakazan";
        private int lessonId;
        private int candidateId;
        private int instructorId;
        private int categoryId;
        private Lesson(LocalDate date, String time, String duration, String candidate, String instructor,
                       String type, String category, String vehicle, String status) {
            this.date = date;
            this.time = time;
            this.duration = duration;
            this.candidate = candidate;
            this.instructor = instructor;
            this.type = type;
            this.category = category;
            this.vehicle = vehicle;
            this.status = status;
        }

        private Lesson() { }
    }

    private void showOperationError(String message, Exception e) {
        if (e != null) {
            e.printStackTrace();
        }

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Greška");
        alert.setHeaderText(message);
        alert.setContentText(
                e == null
                        ? "Operacija nije izvršena. Pokušajte ponovo."
                        : "Provjerite unesene podatke i konekciju s bazom podataka."
        );
        alert.setGraphic(null);
        alert.showAndWait();
    }
}
