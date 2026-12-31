package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.service.AdminDashboardService;
import ba.unze.drivedesk.drivedesk.service.NotificationService;
import ba.unze.drivedesk.drivedesk.service.ThemeManager;
import ba.unze.drivedesk.drivedesk.model.UserProfile;
import ba.unze.drivedesk.drivedesk.service.UserProfileService;
import javafx.animation.ScaleTransition;
import javafx.animation.PauseTransition;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import javafx.util.StringConverter;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.DatePicker;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import java.text.NumberFormat;
import java.util.function.Consumer;
import java.util.prefs.Preferences;
import java.util.ArrayList;
import java.util.List;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
public class DashboardController {

    private static final Insets DEFAULT_CONTENT_PADDING = new Insets(24, 30, 40, 30);
    private static final String HEADER_DECORATION_PROPERTY = "drivedeskHeaderDecoration";

    @FXML private HBox dashboardStatsRow;
    @FXML private VBox reminderForm;
    @FXML private TextField reminderField;
    @FXML private VBox reminderList;
    @FXML private Label emptyReminders;
    @FXML private VBox contentArea;
    @FXML private HBox statistikaNav;
    @FXML private HBox profilNav;
    @FXML private Label headerWelcomeLabel;
    @FXML private Label headerProfileName;
    @FXML private Label headerProfileRole;
    @FXML private Label dateLabel;
    @FXML private TextField headerSearchField;
    @FXML private ImageView headerProfileAvatar;
    @FXML private DatePicker scheduleDatePicker;
    @FXML private Label scheduleTitle, scheduleCountLabel, scheduleInfoLabel;
    @FXML private Label scheduleEmptyTitle, scheduleEmptyDescription;
    @FXML private Label todayLessonsValue, todayLessonsNote;
    @FXML private Label activeCandidatesValue, activeCandidatesNote;
    @FXML private Label weeklyExamsValue, weeklyExamsNote;
    @FXML private Label monthlyRevenueValue, monthlyRevenueNote;
    @FXML private Label passRateValue, passedExamsValue, failedExamsValue, scheduledExamsValue;
    @FXML private Label examStatsMessage, chartEmptyMessage;
    @FXML private LineChart<String, Number> incomeLessonsChart;
    @FXML private Arc passRateArc;
    @FXML private VBox scheduleRows, scheduleEmptyState;
    @FXML private ScrollPane scheduleScroll;
    @FXML private HBox kandidatiNav, instruktoriNav, casoviNav;

    @FXML private Region notificationDot;
    @FXML private Label notificationBadgeLabel;
    @FXML private StackPane notificationBellBtn;
    @FXML private Button themeToggleButton;
    private final Consumer<Boolean> themeListener = this::updateThemeButton;

    private void updateThemeButton(boolean dark) {
        themeToggleButton.setText(dark ? "☀" : "☾");
        themeToggleButton.setAccessibleText(dark ? "Svijetla tema" : "Tamna tema");
        themeToggleButton.setTooltip(new Tooltip(dark ? "Svijetla tema" : "Tamna tema"));
    }

    @FXML private void toggleThemeFromHeader() {
        ThemeManager.toggleDarkMode();
    }


    private final NotificationService notificationService = new NotificationService();
    private final Timeline notificationRefreshTimer = new Timeline(new KeyFrame(Duration.seconds(30), e -> refreshNotificationBadge()));

    private final AdminDashboardService adminDashboardService = new AdminDashboardService();
    private final Timeline headerDateTimer = new Timeline(new KeyFrame(Duration.minutes(1),
            event -> updateHeaderDate()));
    private final PauseTransition searchDelay = new PauseTransition(Duration.millis(400));
    private final ContextMenu searchMenu = new ContextMenu();
    private LocalDate headerDay;

    private final UserProfileService userProfileService = new UserProfileService();
    private List<Node> homeContent;
    private ProfileController profileController;

    @FXML
    private void initialize() {
        homeContent = new ArrayList<>(contentArea.getChildren());
        configureDashboardStatHover();
        loadLoggedInUserInfo();
        initializeHomeDashboard();
        initializeNotificationBadge();
    }

    private static final DateTimeFormatter HEADER_DATE =
            DateTimeFormatter.ofPattern("d. MMMM yyyy.", Locale.forLanguageTag("bs-BA"));
    private static final DateTimeFormatter TABLE_DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final DateTimeFormatter TABLE_TIME = DateTimeFormatter.ofPattern("HH:mm");

    private void initializeHomeDashboard() {
        updateHeaderDate();
        headerDateTimer.setCycleCount(Animation.INDEFINITE);
        dateLabel.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                headerDateTimer.stop();
                searchDelay.stop();
                searchMenu.hide();
            } else {
                updateHeaderDate();
                headerDateTimer.play();
            }
        });
        if (dateLabel.getScene() != null) headerDateTimer.play();

        scheduleDatePicker.setConverter(new StringConverter<LocalDate>() {
            @Override public String toString(LocalDate date) {
                return date == null ? "" : date.format(TABLE_DATE);
            }
            @Override public LocalDate fromString(String text) {
                return text == null || text.isBlank() ? null : LocalDate.parse(text, TABLE_DATE);
            }
        });
        scheduleDatePicker.setValue(LocalDate.now());
        scheduleDatePicker.valueProperty().addListener((obs, oldDate, newDate) -> {
            if (newDate != null && isHomeVisible()) refreshSchedule();
        });

        searchDelay.setOnFinished(event -> {
            if (headerSearchField.isFocused()) searchDashboard();
        });
        searchMenu.setAutoHide(true);
        searchMenu.setHideOnEscape(true);
        headerSearchField.setTooltip(new Tooltip("Ime, JMBG, instruktor, datum ili vrijeme termina. Pritisnite Enter."));
        headerSearchField.textProperty().addListener((obs, oldText, newText) -> {
            searchDelay.stop();
            searchMenu.hide();
            if (newText != null && newText.trim().length() >= 2) searchDelay.playFromStart();
        });

        loadHeaderAvatar();
        refreshSchedule();
        refreshDashboardSummary();
    }

    private void updateHeaderDate() {
        LocalDate today = LocalDate.now();
        LocalDate previous = headerDay;
        headerDay = today;
        dateLabel.setText("Pregled rada autoškole za danas • " + today.format(HEADER_DATE));
        // Ako aplikacija ostane otvorena preko ponoci, danasnji prikaz prati novi dan.
        if (previous != null && !previous.equals(today)) {
            if (previous.equals(scheduleDatePicker.getValue())) {
                scheduleDatePicker.setValue(today);
            } else if (isHomeVisible()) {
                refreshSchedule();
            }
        }
    }

    private boolean isHomeVisible() {
        return contentArea.getChildren().contains(dashboardStatsRow);
    }

    private void refreshSchedule() {
        LocalDate date = scheduleDatePicker.getValue();
        if (date == null) return;
        scheduleTitle.setText(date.equals(LocalDate.now())
                ? "Današnji časovi vožnje" : "Časovi vožnje");

        scheduleRows.getChildren().clear();
        try {
            var overview = adminDashboardService.loadDay(date);
            var rows = overview.drivingLessons();
            long scheduled = rows.stream()
                    .filter(row -> row.lesson().getLessonStatus() == LessonStatus.SCHEDULED)
                    .count();
            scheduleCountLabel.setText(rows.size() + " termina");
            // I kada postoje odrzani/otkazani zapisi informisemo da nema zakazanih.
            scheduleInfoLabel.setText("Nema zakazanih časova za odabrani datum.");
            setVisible(scheduleInfoLabel, !rows.isEmpty() && scheduled == 0);

            todayLessonsValue.setText(Long.toString(overview.scheduledToday() + overview.completedToday()));
            todayLessonsNote.setText(overview.scheduledToday() + " zakazano • "
                    + overview.completedToday() + " održano");

            if (rows.isEmpty()) {
                showScheduleEmpty("Nema zakazanih časova",
                        "Za " + date.format(TABLE_DATE) + " nema časova vožnje.");
            } else {
                for (var row : rows) scheduleRows.getChildren().add(createScheduleRow(row));
                setVisible(scheduleEmptyState, false);
                setVisible(scheduleScroll, true);
                scheduleScroll.setVvalue(0);
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
            scheduleCountLabel.setText("—");
            todayLessonsValue.setText("—");
            todayLessonsNote.setText("Podaci nisu dostupni");
            setVisible(scheduleInfoLabel, false);
            showScheduleEmpty("Učitavanje časova nije uspjelo", "Provjerite vezu s bazom podataka.");
        }
    }

    private void refreshDashboardSummary() {
        try {
            AdminDashboardService.DashboardSummary summary = adminDashboardService.loadDashboard(LocalDate.now());
            activeCandidatesValue.setText(Long.toString(summary.activeCandidates()));
            activeCandidatesNote.setText("Aktivni kandidati u obuci");
            todayLessonsValue.setText(Long.toString(summary.lessonsToday()));
            weeklyExamsValue.setText(Long.toString(summary.examsThisWeek()));
            weeklyExamsNote.setText("Termini od ponedjeljka do nedjelje");

            NumberFormat moneyFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("bs-BA"));
            moneyFormat.setMinimumFractionDigits(0);
            moneyFormat.setMaximumFractionDigits(2);
            monthlyRevenueValue.setText(moneyFormat.format(summary.monthlyRevenue()) + " KM");
            monthlyRevenueNote.setText("Uplate u tekućem mjesecu");

            long completed = summary.passedExams() + summary.failedExams();
            int passRate = completed == 0 ? 0 : (int) Math.round(summary.passedExams() * 100.0 / completed);
            passRateValue.setText(passRate + "%");
            passRateArc.setLength(-360.0 * passRate / 100.0);
            passedExamsValue.setText("●  Položili: " + summary.passedExams());
            failedExamsValue.setText("●  Pali: " + summary.failedExams());
            scheduledExamsValue.setText("●  Zakazani: " + summary.scheduledExams());
            examStatsMessage.setText(completed == 0 && summary.scheduledExams() == 0
                    ? "Nema podataka o ispitima." : "Rezultati svih evidentiranih ispita.");

            XYChart.Series<String, Number> lessonsSeries = new XYChart.Series<>();
            lessonsSeries.setName("Časovi");
            XYChart.Series<String, Number> revenueSeries = new XYChart.Series<>();
            revenueSeries.setName("Prihod");
            for (AdminDashboardService.MonthlyMetric metric : summary.monthlyMetrics()) {
                String monthLabel = metric.month().getMonth().getDisplayName(TextStyle.SHORT,
                        Locale.forLanguageTag("bs-BA")) + " '" + String.format("%02d", metric.month().getYear() % 100);
                lessonsSeries.getData().add(new XYChart.Data<>(monthLabel, metric.lessons()));
                revenueSeries.getData().add(new XYChart.Data<>(monthLabel, metric.revenue().doubleValue()));
            }
            incomeLessonsChart.getData().setAll(lessonsSeries, revenueSeries);
            boolean hasChartData = summary.monthlyMetrics().stream()
                    .anyMatch(m -> m.lessons() > 0 || m.revenue().signum() > 0);
            setVisible(chartEmptyMessage, !hasChartData);

            reminderList.getChildren().clear();
            for (AdminDashboardService.DashboardReminder reminder : summary.reminders()) {
                Label title = new Label(reminder.title());
                title.getStyleClass().add("reminder-text");
                Label detail = new Label(reminder.detail());
                detail.setWrapText(true);
                detail.getStyleClass().add("reminder-note");
                VBox row = new VBox(2, title, detail);
                row.getStyleClass().add("reminder-row");
                reminderList.getChildren().add(row);
            }
            boolean hasReminders = !summary.reminders().isEmpty();
            setVisible(emptyReminders, !hasReminders);
        } catch (RuntimeException exception) {
            activeCandidatesValue.setText("—");
            todayLessonsValue.setText("—");
            weeklyExamsValue.setText("—");
            monthlyRevenueValue.setText("—");
            passRateValue.setText("—");
            weeklyExamsNote.setText("Podaci nisu dostupni");
            monthlyRevenueNote.setText("Podaci nisu dostupni");
            chartEmptyMessage.setText("Podaci nisu dostupni. Provjerite vezu s bazom.");
            setVisible(chartEmptyMessage, true);
            examStatsMessage.setText("Podaci o ispitima nisu dostupni.");
            incomeLessonsChart.getData().clear();
            reminderList.getChildren().clear();
            setVisible(emptyReminders, true);
            exception.printStackTrace();
        }
    }

    private void showScheduleEmpty(String title, String description) {
        scheduleEmptyTitle.setText(title);
        scheduleEmptyDescription.setText(description);
        setVisible(scheduleScroll, false);
        setVisible(scheduleEmptyState, true);
    }

    private GridPane createScheduleRow(AdminDashboardService.LessonRow entry) {
        Lesson lesson = entry.lesson();
        GridPane row = new GridPane();
        row.getStyleClass().add("dashboard-schedule-row");
        row.setHgap(10);
        row.setAlignment(Pos.CENTER_LEFT);
        double[] widths = {16, 22, 22, 18, 12, 10};
        for (double width : widths) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(width);
            column.setMinWidth(0);
            row.getColumnConstraints().add(column);
        }

        addScheduleCell(row, lesson.getLessonDate().format(TABLE_TIME), 0);
        addScheduleCell(row, entry.candidateName(), 1);
        addScheduleCell(row, entry.instructorName(), 2);
        addScheduleCell(row, lesson.getVehicle() == null || lesson.getVehicle().isBlank()
                ? "—" : lesson.getVehicle(), 3);
        addScheduleCell(row, entry.categoryCode(), 4);
        Label status = addScheduleCell(row, AdminDashboardService.statusText(lesson.getLessonStatus()), 5);
        status.getStyleClass().add(switch (lesson.getLessonStatus()) {
            case SCHEDULED -> "dashboard-schedule-booked";
            case COMPLETED -> "dashboard-schedule-done";
            case CANCELLED -> "dashboard-schedule-cancelled";
        });
        return row;
    }

    private Label addScheduleCell(GridPane row, String value, int column) {
        Label cell = new Label(value);
        cell.setMinWidth(0);
        cell.setMaxWidth(Double.MAX_VALUE);
        cell.setTooltip(new Tooltip(value));
        row.add(cell, column, 0);
        return cell;
    }

    @FXML
    private void openScheduleFromHome() {
        LocalDate date = scheduleDatePicker.getValue();
        loadPageIntoContentArea("casovi", casoviNav, controller -> {
            if (controller instanceof CasoviController lessons) {
                lessons.showDashboardDay(date == null ? LocalDate.now() : date, "");
            }
        });
    }

    @FXML
    private void searchDashboard() {
        searchDelay.stop();
        String query = headerSearchField.getText();
        if (query == null || query.isBlank()) {
            searchMenu.hide();
            return;
        }

        List<MenuItem> items = new ArrayList<>();
        try {
            var results = adminDashboardService.search(query);
            for (var result : results.hits()) {
                MenuItem item = new MenuItem(result.description());
                item.setOnAction(event -> openSearchResult(result));
                items.add(item);
            }
            if (items.isEmpty()) {
                items.add(searchMessage("Nema rezultata za uneseni pojam."));
            } else if (results.total() > results.hits().size()) {
                items.add(new SeparatorMenuItem());
                items.add(searchMessage("Prikaz " + results.hits().size() + " od " + results.total()
                        + " rezultata. Precizirajte pretragu."));
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
            items.add(searchMessage("Pretraga nije uspjela. Provjerite vezu s bazom."));
        }
        searchMenu.getItems().setAll(items);
        if (headerSearchField.getScene() != null
                && headerSearchField.getScene().getWindow() != null
                && headerSearchField.getScene().getWindow().isShowing()
                && !searchMenu.isShowing()) {
            searchMenu.show(headerSearchField, Side.BOTTOM, 0, 0);
        }
    }

    private MenuItem searchMessage(String text) {
        MenuItem item = new MenuItem(text);
        item.setDisable(true);
        return item;
    }

    private void openSearchResult(AdminDashboardService.SearchHit result) {
        searchMenu.hide();
        searchDelay.stop();
        headerSearchField.clear();
        switch (result.kind()) {
            case CANDIDATE -> loadPageIntoContentArea("kandidati", kandidatiNav, controller -> {
                if (controller instanceof CandidatePageController candidates) {
                    candidates.showDashboardCandidate(result.filterText(), result.archived());
                }
            });
            case INSTRUCTOR -> loadPageIntoContentArea("instruktori", instruktoriNav, controller -> {
                if (controller instanceof InstructorPageController instructors) {
                    instructors.showDashboardInstructor(result.filterText());
                }
            });
            case LESSON -> loadPageIntoContentArea("casovi", casoviNav, controller -> {
                if (controller instanceof CasoviController lessons) {
                    lessons.showDashboardDay(result.date(), result.filterText());
                }
            });
        }
    }

    /** Koristi isti per-user Preferences kljuc kao postojeci ProfileController. */
    private void loadHeaderAvatar() {
        setHeaderAvatar(null);
        User user = UserSession.getCurrentUser();
        if (user == null) return;
        try {
            Preferences preferences = Preferences.userRoot()
                    .node("DriveDesk/profileAppearance/" + user.getUserId());
            String avatar = preferences.get("avatar", "");
            if (avatar.isBlank()) return;
            Path path = Path.of(avatar);
            if (!Files.isRegularFile(path)) return;
            try (InputStream stream = Files.newInputStream(path)) {
                setHeaderAvatar(new Image(stream));
            }
        } catch (IOException | RuntimeException e) {
            // Nedostupna slika ne smije sprijeciti otvaranje dashboarda.
            setHeaderAvatar(null);
        }
    }

    private void setHeaderAvatar(Image image) {
        if (image == null || image.isError() || image.getWidth() <= 0 || image.getHeight() <= 0) {
            headerProfileAvatar.setImage(null);
            headerProfileAvatar.setViewport(null);
            setVisible(headerProfileAvatar, false);
            return;
        }
        double size = Math.min(image.getWidth(), image.getHeight());
        headerProfileAvatar.setViewport(new Rectangle2D(
                (image.getWidth() - size) / 2, (image.getHeight() - size) / 2, size, size));
        headerProfileAvatar.setImage(image);
        setVisible(headerProfileAvatar, true);
    }

    private void loadLoggedInUserInfo() {
        User currentUser = UserSession.getCurrentUser();

        if (currentUser == null) {
            return;
        }

        String username = currentUser.getUsername();

        String fullName = username;

        try {
            UserProfile profile = userProfileService.getCurrentUserProfile();

            if (profile != null
                    && profile.getFullName() != null
                    && !profile.getFullName().isBlank()) {

                fullName = profile.getFullName().trim();
            }

        } catch (RuntimeException exception) {
            exception.printStackTrace();
        }

        String role = currentUser.getRoleName();

        String roleLabel;

        if (role == null || role.isBlank()) {
            roleLabel = "Korisnik";
        } else if (role.equalsIgnoreCase("ADMIN")) {
            roleLabel = "Administrator";
        } else if (role.equalsIgnoreCase("EMPLOYEE")
                || role.equalsIgnoreCase("INSTRUCTOR")) {
            roleLabel = "Instruktor";
        } else {
            roleLabel = role;
        }

        headerWelcomeLabel.setText("Dobrodošli, " + fullName);
        headerProfileName.setText(fullName);
        headerProfileRole.setText(roleLabel);
    }
    private void configureDashboardStatHover() {
        if (dashboardStatsRow == null) return;
        for (Node card : dashboardStatsRow.getChildren()) {
            ScaleTransition scale = new ScaleTransition(Duration.millis(170), card);
            scale.setInterpolator(Interpolator.EASE_OUT);
            card.setOnMouseEntered(event -> {
                card.setViewOrder(-1);
                scale.stop();
                scale.setOnFinished(null);
                scale.setToX(1.035);
                scale.setToY(1.035);
                scale.play();
            });
            card.setOnMouseExited(event -> {
                scale.stop();
                scale.setToX(1);
                scale.setToY(1);
                scale.setOnFinished(finished -> card.setViewOrder(0));
                scale.play();
            });
        }
    }

    @FXML
    private void openPage(MouseEvent event) {
        Node clickedItem = (Node) event.getSource();
        String id = clickedItem.getId();

        if ("pocetnaNav".equals(id)) {
            contentArea.setPadding(DEFAULT_CONTENT_PADDING);
            contentArea.getChildren().setAll(homeContent);
            ThemeManager.install(contentArea.getScene());
            updateHeaderDate();
            loadLoggedInUserInfo();
            loadHeaderAvatar();
            refreshSchedule();
            refreshDashboardSummary();
            refreshNotificationBadge();
            setActiveNavigation(clickedItem);
            return;
        }

        String pageName = switch (id) {
            case "kandidatiNav" -> "kandidati";
            case "instruktoriNav" -> "instruktori";
            case "casoviNav" -> "casovi";
            case "uplateNav" -> "uplate";
            case "ispitiNav" -> "ispiti";
            case "izvjestajiNav" -> "izvjestaji";
            case "statistikaNav" -> "statistika";
            case "dokumentacijaNav" -> "dokumentacija";
            case "korisniciNav" -> "korisnici";
            case "profilNav" -> "profil-admin";
            default -> null;
        };

        if (pageName == null) return;
        loadPageIntoContentArea(pageName, clickedItem);
    }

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
        loadPageIntoContentArea("obavijesti", null, controller -> {
            if (controller instanceof NotificationsController notifications) {
                notifications.setOnUnreadCountChanged(this::updateNotificationBadge);
                if (openComposer) notifications.openComposeFromPopover();
            }
        });
    }

    @FXML
    private void openProfileFromHeader() {
        loadPageIntoContentArea("profil-admin", profilNav);
    }

    @FXML
    private void openStatisticsFromHome() {
        loadPageIntoContentArea("statistika", statistikaNav);
    }

    static void decoratePageHeader(Node node) {
        if (node instanceof StackPane header
                && (header.getStyleClass().contains("candidate-hero")
                || header.getStyleClass().contains("lesson-hero")
                || header.getStyleClass().contains("hero-banner")
                || header.getStyleClass().contains("rep-hero"))) {
            addHeaderDecoration(header);
            return;
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                decoratePageHeader(child);
            }
        }
    }

    static void addHeaderDecoration(StackPane header) {
        if (header == null || Boolean.TRUE.equals(header.getProperties().get(HEADER_DECORATION_PROPERTY))) {
            return;
        }
        header.getProperties().put(HEADER_DECORATION_PROPERTY, true);

        Pane decoration = new Pane();
        decoration.setMouseTransparent(true);
        decoration.setMinSize(0, 0);
        decoration.setPrefSize(0, 0);
        decoration.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        Circle ambient = new Circle(135, Color.rgb(129, 140, 248, 0.16));
        ambient.layoutXProperty().bind(decoration.widthProperty().multiply(0.23));
        ambient.setLayoutY(34);

        Circle light = new Circle(95, Color.rgb(255, 255, 255, 0.06));
        light.layoutXProperty().bind(decoration.widthProperty().multiply(0.78));
        light.setLayoutY(-10);
        Circle violet = new Circle(58, Color.rgb(124, 58, 237, 0.24));
        violet.layoutXProperty().bind(decoration.widthProperty().multiply(0.91));
        violet.setLayoutY(72);
        Circle blue = new Circle(42, Color.rgb(56, 189, 248, 0.10));
        blue.layoutXProperty().bind(decoration.widthProperty().multiply(0.12));
        blue.setLayoutY(88);
        decoration.getChildren().addAll(ambient, light, violet, blue);

        Rectangle clip = new Rectangle();
        clip.setArcWidth(28);
        clip.setArcHeight(28);
        clip.widthProperty().bind(decoration.widthProperty());
        clip.heightProperty().bind(decoration.heightProperty());
        decoration.setClip(clip);
        header.getChildren().add(0, decoration);

        Timeline motion = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(ambient.translateXProperty(), -20.0, Interpolator.EASE_BOTH),
                        new KeyValue(ambient.opacityProperty(), 0.45, Interpolator.EASE_BOTH)),
                new KeyFrame(Duration.seconds(4.5),
                        new KeyValue(ambient.translateXProperty(), 360.0, Interpolator.EASE_BOTH),
                        new KeyValue(ambient.opacityProperty(), 0.85, Interpolator.EASE_BOTH)));
        motion.setAutoReverse(true);
        motion.setCycleCount(Animation.INDEFINITE);
        header.sceneProperty().addListener((observable, previous, current) -> {
            if (current == null) {
                motion.stop();
            } else {
                motion.play();
            }
        });
        if (header.getScene() != null) {
            motion.play();
        }
    }

    private void loadPageIntoContentArea(String pageName, Node navItem) {
        loadPageIntoContentArea(pageName, navItem, controller -> {});
    }

    private void loadPageIntoContentArea(String pageName, Node navItem, Consumer<Object> preparePage) {
        searchDelay.stop();
        searchMenu.hide();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ba/unze/drivedesk/drivedesk/" + pageName + ".fxml"));

            if ("postavke".equals(pageName)) {
                loader.setController(new SettingsController());
            }

            Node page = loader.load();
            preparePage.accept(loader.getController());
            if (loader.getController() instanceof ProfileController profile) {
                    // Ista slika kao na profilu; promjena ili reset se odmah vide u zaglavlju.
                    if (loader.getNamespace().get("avatarImage") instanceof ImageView avatar) {
                        setHeaderAvatar(avatar.getImage());
                        avatar.imageProperty().addListener((obs, oldImage, newImage) -> setHeaderAvatar(newImage));
                    }
                    profile.restoreEditsFrom(profileController);
                    profileController = profile;
                    profile.setNavigation(destination -> {
                        String navId = switch (destination) {
                            case "kandidati" -> "kandidatiNav";
                            case "instruktori" -> "instruktoriNav";
                            case "casovi" -> "casoviNav";
                            case "izvjestaji" -> "izvjestajiNav";
                            case "dokumentacija" -> "dokumentacijaNav";
                            default -> null;
                        };
                        if (navId != null && page.getScene() != null) {
                            Node navigation = page.getScene().getRoot().lookup("#" + navId);
                            if (navigation != null) loadPageIntoContentArea(destination, navigation);
                        }
                    });
            }
            if (List.of("kandidati", "instruktori", "casovi", "uplate", "ispiti", "korisnici",
                    "statistika", "dokumentacija", "izvjestaji").contains(pageName)) {
                decoratePageHeader(page);
            }
            if (page instanceof Region region) {
                region.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                VBox.setVgrow(region, Priority.ALWAYS);
            }
            contentArea.setPadding(DEFAULT_CONTENT_PADDING);
            contentArea.getChildren().setAll(page);
            ThemeManager.install(contentArea.getScene());
            if (navItem != null) {
                setActiveNavigation(navItem);
            } else if ("obavijesti".equals(pageName) && profilNav != null) {
                for (Node item : profilNav.getParent().getChildrenUnmodifiable()) {
                    item.getStyleClass().remove("active");
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void setActiveNavigation(Node selected) {
        // Ukloni aktivnu klasu sa svih stavki, pa je dodaj odabranoj.
        for (Node node : selected.getParent().getChildrenUnmodifiable()) {
            node.getStyleClass().remove("active");
        }
        selected.getStyleClass().add("active");
    }

    @FXML
    private void showReminderForm() {
        setVisible(reminderForm, true);
        reminderField.clear();
        reminderField.requestFocus();
    }

    @FXML
    private void cancelReminder() {
        reminderField.clear();
        setVisible(reminderForm, false);
    }

    @FXML
    private void saveReminder() {
        String text = reminderField.getText().trim();
        if (text.isEmpty()) return;
        reminderList.getChildren().add(0, createReminderRow(text));
        updateEmptyState();
        reminderField.clear();
        setVisible(reminderForm, false);
    }

    private HBox createReminderRow(String text) {
        Label label = new Label("•  " + text);
        label.setWrapText(true);
        label.getStyleClass().add("reminder-text");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button delete = new Button("✕");
        delete.getStyleClass().add("reminder-delete-button");
        HBox row = new HBox(8, label, spacer, delete);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("reminder-row");
        delete.setOnAction(e -> {
            reminderList.getChildren().remove(row);
            updateEmptyState();
        });
        return row;
    }

    private void updateEmptyState() {
        setVisible(emptyReminders, reminderList.getChildren().isEmpty());
    }

    private void setVisible(Node node, boolean visible) {
        node.setVisible(visible);
        node.setManaged(visible);
    }

    @FXML
    private void handleLogout() {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/ba/unze/drivedesk/drivedesk/login.fxml"
                    )
            );

            Parent loginRoot = loader.load();

            Stage stage = (Stage) contentArea.getScene().getWindow();

            notificationRefreshTimer.stop();
            UserSession.clear();

            stage.setTitle("DriveDesk - Prijava");
            stage.setScene(new Scene(loginRoot));
            stage.show();

        } catch (IOException | RuntimeException e) {
            e.printStackTrace();
        }
    }
}
