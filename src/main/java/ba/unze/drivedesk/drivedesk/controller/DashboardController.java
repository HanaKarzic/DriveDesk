package ba.unze.drivedesk.drivedesk.controller;

import javafx.animation.ScaleTransition;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Arc;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import ba.unze.drivedesk.drivedesk.dao.CandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.LessonDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLLessonDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLPaymentDAO;
import ba.unze.drivedesk.drivedesk.dao.PaymentDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Exam;
import ba.unze.drivedesk.drivedesk.model.ExamStatus;
import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.Payment;
import ba.unze.drivedesk.drivedesk.model.TrainingStatus;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.service.ExamService;
import ba.unze.drivedesk.drivedesk.service.NotificationService;
import ba.unze.drivedesk.drivedesk.service.ThemeManager;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
public class DashboardController {

    private static final Insets DEFAULT_CONTENT_PADDING = new Insets(24, 30, 40, 30);
    private static final DateTimeFormatter HEADER_DATE_FMT = DateTimeFormatter.ofPattern("d. MMMM yyyy.", Locale.forLanguageTag("bs-BA"));

    private final NotificationService notificationService = new NotificationService();
    private final CandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final LessonDAO lessonDAO = new MySQLLessonDAO();
    private final PaymentDAO paymentDAO = new MySQLPaymentDAO();
    private final ExamService examService = new ExamService();

    @FXML private Label dateLabel;
    @FXML private HBox dashboardStatsRow;
    @FXML private Label statActiveCandidatesValue;
    @FXML private Label statActiveCandidatesNote;
    @FXML private Label statTodayLessonsValue;
    @FXML private Label statTodayLessonsNote;
    @FXML private Label statWeekExamsValue;
    @FXML private Label statWeekExamsNote;
    @FXML private Label statMonthlyRevenueValue;
    @FXML private Label statMonthlyRevenueNote;
    @FXML private Label donutValueLabel;
    @FXML private Arc donutPassedArc;
    @FXML private Arc donutFailedArc;
    @FXML private Arc donutPendingArc;
    @FXML private Label donutPassedLabel;
    @FXML private Label donutFailedLabel;
    @FXML private Label donutPendingLabel;
    @FXML private Label donutFooterLabel;
    @FXML private Label todayLessonsCountLabel;
    @FXML private VBox reminderForm;
    @FXML private TextField reminderField;
    @FXML private VBox reminderList;
    @FXML private Label emptyReminders;
    @FXML private VBox contentArea;
    @FXML private HBox statistikaNav;
    @FXML private Region notificationDot;
    @FXML private Label notificationBadgeLabel;
    @FXML private StackPane notificationBellBtn;
    @FXML private StackPane themeToggleBtn;
    @FXML private Label themeToggleIcon;

    private List<Node> homeContent;

    @FXML
    private void initialize() {
        homeContent = new ArrayList<>(contentArea.getChildren());
        contentArea.sceneProperty().addListener((obs, oldScene, newScene) -> ThemeManager.install(newScene));
        ThemeManager.install(contentArea.getScene());
        updateThemeToggleIcon(ThemeManager.isDarkMode());
        ThemeManager.addListener(this::updateThemeToggleIcon);
        configureDashboardStatHover();
        if (dateLabel != null) {
            dateLabel.setText("Pregled rada autoškole za danas • " + LocalDate.now().format(HEADER_DATE_FMT));
        }
        refreshDashboardStatistics();
        refreshNotificationBadge();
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
            setActiveNavigation(clickedItem);
            refreshDashboardStatistics();
            refreshNotificationBadge();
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
            case "postavkeNav" -> "postavke";
            default -> null;
        };

        if (pageName == null) return;
        loadPageIntoContentArea(pageName, clickedItem);
    }

    @FXML
    private void openStatisticsFromHome() {
        loadPageIntoContentArea("statistika", statistikaNav);
    }

    @FXML
    private void toggleThemeFromHeader() {
        ThemeManager.toggleDarkMode();
    }

    private void updateThemeToggleIcon(boolean dark) {
        if (themeToggleIcon != null) {
            themeToggleIcon.setText(dark ? "☀" : "🌙");
        }
        if (themeToggleBtn != null) {
            javafx.scene.control.Tooltip.install(themeToggleBtn,
                    new javafx.scene.control.Tooltip(dark ? "Prebaci na svijetli način" : "Prebaci na tamni način"));
        }
    }

    @FXML
    private void openNotificationsFromHeader() {
        NotificationPopover.show(notificationBellBtn, UserSession.getCurrentUser(), notificationService,
                () -> loadNotificationPage(true),
                () -> loadNotificationPage(false),
                this::updateNotificationBadge);
    }

    private void loadNotificationPage(boolean openComposer) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ba/unze/drivedesk/drivedesk/obavijesti.fxml"));
            Node page = loader.load();
            decoratePageHeader(page);
            if (loader.getController() instanceof NotificationsController controller) {
                controller.setOnUnreadCountChanged(this::updateNotificationBadge);
                if (openComposer) controller.openComposeFromPopover();
            }
            if (page instanceof javafx.scene.layout.Region region) {
                region.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                VBox.setVgrow(region, Priority.ALWAYS);
            }
            contentArea.setPadding(new Insets(18, 28, 18, 28));
            contentArea.getChildren().setAll(page);
            for (Node node : statistikaNav.getParent().getChildrenUnmodifiable()) {
                node.getStyleClass().remove("active");
            }
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private void refreshDashboardStatistics() {
        LocalDate today = LocalDate.now();
        YearMonth currentMonth = YearMonth.from(today);
        YearMonth previousMonth = currentMonth.minusMonths(1);
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));

        try {
            List<Candidate> candidates = candidateDAO.findAll();
            long activeCandidates = candidates.stream()
                    .filter(c -> c.getTrainingStatus() == null || c.getTrainingStatus() == TrainingStatus.ACTIVE)
                    .count();
            long newThisMonth = candidates.stream()
                    .filter(c -> c.getCreatedAt() != null && YearMonth.from(c.getCreatedAt()).equals(currentMonth))
                    .count();
            if (statActiveCandidatesValue != null) {
                statActiveCandidatesValue.setText(String.valueOf(activeCandidates));
            }
            if (statActiveCandidatesNote != null) {
                statActiveCandidatesNote.setText("+" + newThisMonth + " ovog mjeseca");
            }

            List<Lesson> lessons = lessonDAO.findAll();
            List<Lesson> todayLessons = lessons.stream()
                    .filter(l -> l.getLessonDate() != null && l.getLessonDate().toLocalDate().equals(today))
                    .toList();
            long todayScheduled = todayLessons.stream().filter(l -> l.getLessonStatus() == LessonStatus.SCHEDULED).count();
            long todayCompleted = todayLessons.stream().filter(l -> l.getLessonStatus() == LessonStatus.COMPLETED).count();
            if (statTodayLessonsValue != null) {
                statTodayLessonsValue.setText(String.valueOf(todayLessons.size()));
            }
            if (statTodayLessonsNote != null) {
                statTodayLessonsNote.setText(todayScheduled + " u toku • " + todayCompleted + " završeno");
            }
            if (todayLessonsCountLabel != null) {
                todayLessonsCountLabel.setText(todayLessons.size() + " termina");
            }

            List<Exam> exams = examService.findAll();
            List<Exam> weekExams = exams.stream()
                    .filter(e -> e.getExamDate() != null
                            && !e.getExamDate().toLocalDate().isBefore(weekStart)
                            && !e.getExamDate().toLocalDate().isAfter(weekEnd))
                    .toList();
            long weekScheduled = weekExams.stream().filter(e -> e.getStatus() == ExamStatus.SCHEDULED).count();
            long weekPassed = weekExams.stream().filter(e -> e.getStatus() == ExamStatus.PASSED).count();
            if (statWeekExamsValue != null) {
                statWeekExamsValue.setText(String.valueOf(weekExams.size()));
            }
            if (statWeekExamsNote != null) {
                statWeekExamsNote.setText(weekScheduled + " zakazanih • " + weekPassed + " položenih");
            }

            long totalPassed = exams.stream().filter(e -> e.getStatus() == ExamStatus.PASSED).count();
            long totalFailed = exams.stream().filter(e -> e.getStatus() == ExamStatus.FAILED).count();
            long totalPending = exams.stream().filter(e -> e.getStatus() == ExamStatus.SCHEDULED || e.getStatus() == ExamStatus.POSTPONED).count();
            long evaluated = totalPassed + totalFailed;
            long passRatePct = evaluated > 0 ? Math.round((totalPassed * 100.0) / evaluated) : 0;
            if (donutValueLabel != null) donutValueLabel.setText(passRatePct + "%");
            if (donutPassedLabel != null) donutPassedLabel.setText("Položili: " + totalPassed);
            if (donutFailedLabel != null) donutFailedLabel.setText("Pali: " + totalFailed);
            if (donutPendingLabel != null) donutPendingLabel.setText("U toku: " + totalPending);
            updateExamDonutArcs(totalPassed, totalFailed, totalPending);
            if (donutFooterLabel != null) {
                donutFooterLabel.setText(exams.isEmpty()
                        ? "Nema podataka o ispitima."
                        : "Ukupno evidentirano " + exams.size() + " ispitnih zapisa.");
            }

            List<Payment> payments = paymentDAO.findAll();
            BigDecimal thisMonthRevenue = BigDecimal.ZERO;
            BigDecimal prevMonthRevenue = BigDecimal.ZERO;
            for (Payment p : payments) {
                if (p.getAmount() == null || p.getPaymentDate() == null) continue;
                YearMonth ym = YearMonth.from(p.getPaymentDate());
                if (ym.equals(currentMonth)) {
                    thisMonthRevenue = thisMonthRevenue.add(p.getAmount());
                } else if (ym.equals(previousMonth)) {
                    prevMonthRevenue = prevMonthRevenue.add(p.getAmount());
                }
            }
            if (statMonthlyRevenueValue != null) {
                statMonthlyRevenueValue.setText(formatKm(thisMonthRevenue));
            }
            if (statMonthlyRevenueNote != null) {
                if (prevMonthRevenue.compareTo(BigDecimal.ZERO) > 0) {
                    BigDecimal diffPct = thisMonthRevenue.subtract(prevMonthRevenue)
                            .multiply(BigDecimal.valueOf(100))
                            .divide(prevMonthRevenue, 0, RoundingMode.HALF_UP);
                    String sign = diffPct.compareTo(BigDecimal.ZERO) >= 0 ? "+" : "";
                    statMonthlyRevenueNote.setText(sign + diffPct.toPlainString() + "% od prošlog mjeseca");
                } else {
                    statMonthlyRevenueNote.setText(thisMonthRevenue.compareTo(BigDecimal.ZERO) > 0
                            ? "Aktivne uplate ovog mjeseca"
                            : "Nema uplata ovog mjeseca");
                }
            }
        } catch (RuntimeException ignored) {
            // Ako baza nije dostupna, kartice ostaju na zadanim vrijednostima bez rušenja ekrana.
        }
    }

    private void updateExamDonutArcs(long passed, long failed, long pending) {
        if (donutPassedArc == null || donutFailedArc == null || donutPendingArc == null) return;
        long total = passed + failed + pending;
        if (total <= 0) {
            donutPassedArc.setLength(0);
            donutFailedArc.setLength(0);
            donutPendingArc.setLength(0);
            return;
        }
        double passedLen = -(passed * 360.0 / total);
        double failedLen = -(failed * 360.0 / total);
        double pendingLen = -(pending * 360.0 / total);

        donutPassedArc.setStartAngle(90);
        donutPassedArc.setLength(passedLen);

        donutFailedArc.setStartAngle(90 + passedLen);
        donutFailedArc.setLength(failedLen);

        donutPendingArc.setStartAngle(90 + passedLen + failedLen);
        donutPendingArc.setLength(pendingLen);
    }

    private String formatKm(BigDecimal amount) {
        BigDecimal value = amount != null ? amount : BigDecimal.ZERO;
        return String.format(Locale.US, "%.2f KM", value.setScale(2, RoundingMode.HALF_UP));
    }

    private void refreshNotificationBadge() {
        User currentUser = UserSession.getCurrentUser();
        if (currentUser == null) {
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

    static void decoratePageHeader(Node node) {
        CardHoverEffects.install(node);
        decoratePageHeaderNode(node);
    }

    private static void decoratePageHeaderNode(Node node) {
        if (node instanceof StackPane header
                && (header.getStyleClass().contains("candidate-hero")
                || header.getStyleClass().contains("lesson-hero")
                || header.getStyleClass().contains("hero-banner")
                || header.getStyleClass().contains("instr-hero")
                || header.getStyleClass().contains("rep-hero")
                || header.getStyleClass().contains("notif-hero")
                || header.getStyleClass().contains("fleet-hero")
                || header.getStyleClass().contains("settings-hero"))) {
            addHeaderDecoration(header);
            return;
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                decoratePageHeaderNode(child);
            }
        }
    }

    public static void addHeaderDecoration(StackPane header) {
        if (header.lookup(".hero-decor-circle-1") != null
                || header.getChildren().stream().anyMatch(child -> child.getStyleClass().contains("hero-decoration-pane"))) {
            return;
        }
        Pane decoration = new Pane();
        decoration.getStyleClass().add("hero-decoration-pane");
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
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(
                    "/ba/unze/drivedesk/drivedesk/" + pageName + ".fxml"));
            Node page = loader.load();
            if ("obavijesti".equals(pageName) && loader.getController() instanceof NotificationsController nc) {
                nc.setOnUnreadCountChanged(this::updateNotificationBadge);
            }
            decoratePageHeader(page);
            if (page instanceof javafx.scene.layout.Region region) {
                region.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
                VBox.setVgrow(region, Priority.ALWAYS);
            }
            contentArea.setPadding("kandidati".equals(pageName) || "instruktori".equals(pageName)
                    || "casovi".equals(pageName)
                    || "uplate".equals(pageName) || "ispiti".equals(pageName)
                    || "statistika".equals(pageName)
                    || "izvjestaji".equals(pageName)
                    || "obavijesti".equals(pageName)
                    ? new Insets(18, 28, 18, 28)
                    : DEFAULT_CONTENT_PADDING);
            contentArea.getChildren().setAll(page);
            if (navItem != null) {
                setActiveNavigation(navItem);
            } else if ("obavijesti".equals(pageName) && statistikaNav != null) {
                for (Node node : statistikaNav.getParent().getChildrenUnmodifiable()) {
                    node.getStyleClass().remove("active");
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

            UserSession.clear();

            stage.setTitle("DriveDesk - Prijava");
            stage.setScene(new Scene(loginRoot));
            stage.show();

        } catch (IOException | RuntimeException e) {
            e.printStackTrace();
        }
    }
}
