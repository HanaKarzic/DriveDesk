package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.dao.CandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.DAOException;
import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.LessonDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLLessonDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLPaymentDAO;
import ba.unze.drivedesk.drivedesk.dao.PaymentDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Exam;
import ba.unze.drivedesk.drivedesk.model.ExamStatus;
import ba.unze.drivedesk.drivedesk.model.ExamType;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.LessonType;
import ba.unze.drivedesk.drivedesk.model.Payment;
import ba.unze.drivedesk.drivedesk.model.TrainingStatus;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.service.ExamService;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Arc;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Kontroler za ekran Statistika i analitika povezan sa stvarnim MySQL podacima.
 * Automatski ograničava prikaz na podatke prijavljenog instruktora ako korisnik nije ADMIN.
 */
public class StatisticsController {

    private enum PeriodFilter {
        THIS_MONTH,
        LAST_3_MONTHS,
        THIS_YEAR,
        ALL_TIME
    }

    private static final Locale BS_LOCALE = Locale.forLanguageTag("bs-BA");
    private static final String[] AVATAR_CLASSES = {
            "avatar-live-indigo", "avatar-live-emerald", "avatar-live-sky", "avatar-live-amber"
    };

    private final CandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();
    private final LessonDAO lessonDAO = new MySQLLessonDAO();
    private final PaymentDAO paymentDAO = new MySQLPaymentDAO();
    private final ExamService examService = new ExamService();

    private PeriodFilter activePeriod = PeriodFilter.ALL_TIME;
    private boolean isAdmin = true;
    private Integer scopedInstructorId;

    private List<Candidate> allCandidates = List.of();
    private List<Instructor> allInstructors = List.of();
    private List<Lesson> allLessons = List.of();
    private List<Payment> allPayments = List.of();
    private List<Exam> allExams = List.of();

    @FXML private VBox bentoRoot;
    @FXML private StackPane heroBannerCard;
    @FXML private Circle heroAmbientOrb;
    @FXML private Label roleChipLabel;
    @FXML private Label heroSubtitleLabel;
    @FXML private Button periodMonthButton;
    @FXML private Button periodQuarterButton;
    @FXML private Button periodYearButton;
    @FXML private Button periodAllButton;

    @FXML private StackPane kpiRevenueCard;
    @FXML private Label kpiRevenueValueLabel;
    @FXML private Label kpiRevenuePillLabel;
    @FXML private Label kpiRevenueDescLabel;

    @FXML private StackPane kpiCandidatesCard;
    @FXML private Label kpiCandidatesValueLabel;
    @FXML private Label kpiCandidatesPillLabel;
    @FXML private Label kpiCandidatesDescLabel;

    @FXML private StackPane kpiLessonsCard;
    @FXML private Label kpiLessonsValueLabel;
    @FXML private Label kpiLessonsPillLabel;
    @FXML private Label kpiLessonsDescLabel;

    @FXML private StackPane kpiPassRateCard;
    @FXML private Label kpiPassRateValueLabel;
    @FXML private Label kpiPassRatePillLabel;
    @FXML private Label kpiPassRateDescLabel;

    @FXML private GridPane chartsRow;
    @FXML private VBox revenueChartCard;
    @FXML private Label revenueChartChipLabel;
    @FXML private HBox revenueBarsContainer;
    @FXML private Label revenueEmptyPill;

    @FXML private VBox examChartCard;
    @FXML private Label examChartChipLabel;
    @FXML private Arc theoryArc;
    @FXML private Arc firstAidArc;
    @FXML private Arc passRateArc;
    @FXML private Label donutValueLabel;
    @FXML private Label theoryStatsLabel;
    @FXML private Label firstAidStatsLabel;
    @FXML private Label practicalStatsLabel;

    @FXML private GridPane bottomRow;
    @FXML private VBox instructorSectionCard;
    @FXML private Label instructorCountChipLabel;
    @FXML private VBox instructorListContainer;

    @FXML private VBox financialSectionCard;
    @FXML private Label collectionRateChipLabel;
    @FXML private Label contractedAmountLabel;
    @FXML private Label collectedAmountLabel;
    @FXML private Label remainingAmountLabel;
    @FXML private ProgressBar collectionProgressBar;
    @FXML private Label cashCountLabel;
    @FXML private Label cashAmountLabel;
    @FXML private ProgressBar cashProgressBar;
    @FXML private Label bankCountLabel;
    @FXML private Label bankAmountLabel;
    @FXML private ProgressBar bankProgressBar;
    @FXML private Label cardCountLabel;
    @FXML private Label cardAmountLabel;
    @FXML private ProgressBar cardProgressBar;

    private Timeline heroAmbientTimeline;
    private Timeline passRateAnimation;

    @FXML
    private void initialize() {
        applyRoundedClip(heroBannerCard, 28);
        applyRoundedClip(kpiRevenueCard, 28);
        applyRoundedClip(kpiCandidatesCard, 28);
        applyRoundedClip(kpiLessonsCard, 28);
        applyRoundedClip(kpiPassRateCard, 28);

        resolveUserScope();
        configureHoverInteractions();
        playHeroAmbientGlow();
        loadData();
        renderStatistics();
        playEntranceAnimations();
    }

    private void resolveUserScope() {
        User currentUser = UserSession.getCurrentUser();
        isAdmin = currentUser == null || currentUser.getRoleName() == null
                || currentUser.getRoleName().equalsIgnoreCase("ADMIN");
        scopedInstructorId = null;

        if (!isAdmin && currentUser != null) {
            try {
                Optional<Instructor> instructor = instructorDAO.findByUserId(currentUser.getUserId());
                if (instructor.isPresent()) {
                    scopedInstructorId = instructor.get().getInstructorId();
                    if (roleChipLabel != null) {
                        roleChipLabel.setText("INSTRUKTOR");
                        if (!roleChipLabel.getStyleClass().contains("role-chip-instructor")) {
                            roleChipLabel.getStyleClass().add("role-chip-instructor");
                        }
                    }
                    if (heroSubtitleLabel != null) {
                        heroSubtitleLabel.setText("Pregled vaših kandidata, održanih časova, prolaznosti i naplate");
                    }
                }
            } catch (DAOException e) {
                scopedInstructorId = null;
            }
        }
    }

    private void loadData() {
        try {
            allInstructors = instructorDAO.findAll();
        } catch (DAOException e) {
            allInstructors = List.of();
        }
        try {
            allCandidates = (scopedInstructorId != null)
                    ? candidateDAO.findByInstructorId(scopedInstructorId)
                    : candidateDAO.findAll();
        } catch (DAOException e) {
            allCandidates = List.of();
        }
        try {
            allLessons = (scopedInstructorId != null)
                    ? lessonDAO.findByInstructorId(scopedInstructorId)
                    : lessonDAO.findAll();
        } catch (DAOException e) {
            allLessons = List.of();
        }
        try {
            allExams = (scopedInstructorId != null)
                    ? examService.findByInstructorId(scopedInstructorId)
                    : examService.findAll();
        } catch (DAOException e) {
            allExams = List.of();
        }
        try {
            List<Payment> payments = paymentDAO.findAll();
            if (scopedInstructorId != null) {
                Set<Integer> allowedCandidateIds = new HashSet<>();
                for (Candidate c : allCandidates) {
                    allowedCandidateIds.add(c.getCandidateId());
                }
                List<Payment> scoped = new ArrayList<>();
                for (Payment p : payments) {
                    if (allowedCandidateIds.contains(p.getCandidateId())) {
                        scoped.add(p);
                    }
                }
                allPayments = scoped;
            } else {
                allPayments = payments;
            }
        } catch (DAOException e) {
            allPayments = List.of();
        }
    }

    private LocalDate resolvePeriodStart() {
        LocalDate today = LocalDate.now();
        return switch (activePeriod) {
            case THIS_MONTH -> today.withDayOfMonth(1);
            case LAST_3_MONTHS -> today.minusMonths(2).withDayOfMonth(1);
            case THIS_YEAR -> today.withDayOfYear(1);
            case ALL_TIME -> null;
        };
    }

    private boolean isWithinPeriod(LocalDate date, LocalDate periodStart) {
        if (periodStart == null) {
            return true;
        }
        if (date == null) {
            return false;
        }
        return !date.isBefore(periodStart);
    }

    private void renderStatistics() {
        LocalDate start = resolvePeriodStart();

        List<Payment> periodPayments = new ArrayList<>();
        BigDecimal periodRevenue = BigDecimal.ZERO;
        for (Payment p : allPayments) {
            LocalDate pd = p.getPaymentDate() != null ? p.getPaymentDate().toLocalDate() : null;
            if (isWithinPeriod(pd, start)) {
                periodPayments.add(p);
                if (p.getAmount() != null) {
                    periodRevenue = periodRevenue.add(p.getAmount());
                }
            }
        }

        List<Lesson> periodLessons = new ArrayList<>();
        int completedLessons = 0;
        int scheduledLessons = 0;
        int theoryCompleted = 0;
        int practicalCompleted = 0;
        for (Lesson l : allLessons) {
            LocalDate ld = l.getLessonDate() != null ? l.getLessonDate().toLocalDate() : null;
            if (!isWithinPeriod(ld, start)) {
                continue;
            }
            periodLessons.add(l);
            if (l.getLessonStatus() == LessonStatus.COMPLETED) {
                completedLessons++;
                if (l.getLessonType() == LessonType.THEORY) {
                    theoryCompleted++;
                } else {
                    practicalCompleted++;
                }
            } else if (l.getLessonStatus() == LessonStatus.SCHEDULED) {
                scheduledLessons++;
            }
        }

        List<Exam> periodExams = new ArrayList<>();
        int passedExams = 0;
        int failedExams = 0;
        for (Exam ex : allExams) {
            LocalDate ed = ex.getExamDate() != null ? ex.getExamDate().toLocalDate() : null;
            if (!isWithinPeriod(ed, start)) {
                continue;
            }
            periodExams.add(ex);
            if (ex.getStatus() == ExamStatus.PASSED) {
                passedExams++;
            } else if (ex.getStatus() == ExamStatus.FAILED) {
                failedExams++;
            }
        }

        int activeCandidates = 0;
        int completedCandidates = 0;
        BigDecimal totalContracted = BigDecimal.ZERO;
        for (Candidate c : allCandidates) {
            if (c.getTrainingStatus() == TrainingStatus.ACTIVE) {
                activeCandidates++;
            } else if (c.getTrainingStatus() == TrainingStatus.COMPLETED) {
                completedCandidates++;
            }
            if (c.getTotalPrice() != null) {
                totalContracted = totalContracted.add(c.getTotalPrice());
            }
        }

        // KPI 1: Revenue
        if (kpiRevenueValueLabel != null) kpiRevenueValueLabel.setText(formatMoney(periodRevenue));
        if (kpiRevenuePillLabel != null) kpiRevenuePillLabel.setText(periodPayments.size() + " uplata");
        if (kpiRevenueDescLabel != null) kpiRevenueDescLabel.setText(periodLabelText());

        // KPI 2: Candidates
        if (kpiCandidatesValueLabel != null) kpiCandidatesValueLabel.setText(String.valueOf(activeCandidates));
        if (kpiCandidatesPillLabel != null) kpiCandidatesPillLabel.setText(allCandidates.size() + " ukupno");
        if (kpiCandidatesDescLabel != null) kpiCandidatesDescLabel.setText(completedCandidates + " završenih obuka");

        // KPI 3: Lessons
        if (kpiLessonsValueLabel != null) kpiLessonsValueLabel.setText(String.valueOf(completedLessons));
        if (kpiLessonsPillLabel != null) kpiLessonsPillLabel.setText(scheduledLessons + " zakazano");
        if (kpiLessonsDescLabel != null) kpiLessonsDescLabel.setText(theoryCompleted + " teorija • " + practicalCompleted + " vožnja");

        // KPI 4: Pass Rate
        int gradedExams = passedExams + failedExams;
        double passRate = gradedExams > 0 ? (passedExams * 100.0 / gradedExams) : 0.0;
        if (kpiPassRateValueLabel != null) kpiPassRateValueLabel.setText(formatPercent(passRate));
        if (kpiPassRatePillLabel != null) kpiPassRatePillLabel.setText(passedExams + " položeno");
        if (kpiPassRateDescLabel != null) kpiPassRateDescLabel.setText("od " + gradedExams + " ocijenjenih ispita");

        renderRevenueBars(periodPayments, periodRevenue);
        renderExamDonut(periodExams, passedExams, gradedExams, passRate);
        renderInstructorBreakdown(periodLessons, periodExams);
        renderFinancialBreakdown(periodPayments, totalContracted, periodRevenue);
    }

    private void renderRevenueBars(List<Payment> payments, BigDecimal totalRevenue) {
        if (revenueChartChipLabel != null) {
            revenueChartChipLabel.setText(formatMoney(totalRevenue));
        }
        if (revenueBarsContainer == null) {
            return;
        }
        revenueBarsContainer.getChildren().clear();

        YearMonth currentMonth = YearMonth.now();
        Map<YearMonth, BigDecimal> monthlyTotals = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            monthlyTotals.put(currentMonth.minusMonths(i), BigDecimal.ZERO);
        }

        for (Payment p : payments) {
            if (p.getPaymentDate() == null || p.getAmount() == null) {
                continue;
            }
            YearMonth ym = YearMonth.from(p.getPaymentDate());
            if (monthlyTotals.containsKey(ym)) {
                monthlyTotals.put(ym, monthlyTotals.get(ym).add(p.getAmount()));
            }
        }

        BigDecimal maxVal = BigDecimal.ZERO;
        for (BigDecimal val : monthlyTotals.values()) {
            if (val.compareTo(maxVal) > 0) {
                maxVal = val;
            }
        }

        boolean hasAny = maxVal.compareTo(BigDecimal.ZERO) > 0;
        if (revenueEmptyPill != null) {
            revenueEmptyPill.setVisible(!hasAny);
            revenueEmptyPill.setManaged(!hasAny);
        }

        for (Map.Entry<YearMonth, BigDecimal> entry : monthlyTotals.entrySet()) {
            YearMonth ym = entry.getKey();
            BigDecimal val = entry.getValue();
            double ratio = hasAny ? val.doubleValue() / maxVal.doubleValue() : 0.0;
            double barHeight = hasAny ? Math.max(8.0, ratio * 135.0) : 14.0;

            VBox col = new VBox(6);
            col.setAlignment(Pos.BOTTOM_CENTER);

            Label valueLabel = new Label(val.compareTo(BigDecimal.ZERO) > 0 ? formatShortMoney(val) : "—");
            valueLabel.getStyleClass().add("revenue-bar-value");

            Rectangle bar = new Rectangle(38, barHeight);
            bar.setArcWidth(8);
            bar.setArcHeight(8);
            if (val.compareTo(BigDecimal.ZERO) > 0) {
                bar.getStyleClass().add(ym.equals(currentMonth) ? "revenue-bar-fill-active" : "revenue-bar-fill");
            } else {
                bar.getStyleClass().add("wireframe-bar-slot");
            }

            String monthName = ym.getMonth().getDisplayName(TextStyle.SHORT, BS_LOCALE);
            if (!monthName.isEmpty()) {
                monthName = monthName.substring(0, 1).toUpperCase(BS_LOCALE) + monthName.substring(1).replace(".", "");
            }
            Label axisLabel = new Label(monthName);
            axisLabel.getStyleClass().add("wireframe-axis-label");

            col.getChildren().addAll(valueLabel, bar, axisLabel);
            revenueBarsContainer.getChildren().add(col);
        }
    }

    private void renderExamDonut(List<Exam> exams, int passedExams, int gradedExams, double passRate) {
        if (examChartChipLabel != null) {
            examChartChipLabel.setText(gradedExams + " ocijenjenih");
        }
        if (donutValueLabel != null) {
            donutValueLabel.setText(Math.round(passRate) + "%");
        }
        int theoryGraded = countGraded(exams, ExamType.THEORY);
        int firstAidGraded = countGraded(exams, ExamType.FIRST_AID);
        int practicalGraded = countGraded(exams, ExamType.PRACTICAL);
        int totalByType = theoryGraded + firstAidGraded + practicalGraded;

        if (totalByType > 0 && theoryArc != null && firstAidArc != null && passRateArc != null) {
            double tLen = -(theoryGraded * 360.0 / totalByType);
            double fLen = -(firstAidGraded * 360.0 / totalByType);
            double pLen = -(practicalGraded * 360.0 / totalByType);
            theoryArc.setStartAngle(90);
            firstAidArc.setStartAngle(90 + tLen);
            passRateArc.setStartAngle(90 + tLen + fLen);
            if (passRateAnimation != null) passRateAnimation.stop();
            passRateAnimation = new Timeline(
                    new KeyFrame(Duration.ZERO,
                            new KeyValue(theoryArc.lengthProperty(), 0.0),
                            new KeyValue(firstAidArc.lengthProperty(), 0.0),
                            new KeyValue(passRateArc.lengthProperty(), 0.0)),
                    new KeyFrame(Duration.millis(550),
                            new KeyValue(theoryArc.lengthProperty(), tLen, Interpolator.EASE_OUT),
                            new KeyValue(firstAidArc.lengthProperty(), fLen, Interpolator.EASE_OUT),
                            new KeyValue(passRateArc.lengthProperty(), pLen, Interpolator.EASE_OUT))
            );
            passRateAnimation.playFromStart();
        } else if (passRateArc != null) {
            if (theoryArc != null) theoryArc.setLength(0);
            if (firstAidArc != null) firstAidArc.setLength(0);
            double targetLength = -(passRate / 100.0) * 360.0;
            if (passRateAnimation != null) passRateAnimation.stop();
            passRateArc.setStartAngle(90);
            passRateArc.setLength(0);
            passRateAnimation = new Timeline(
                    new KeyFrame(Duration.ZERO, new KeyValue(passRateArc.lengthProperty(), 0.0)),
                    new KeyFrame(Duration.millis(550), new KeyValue(passRateArc.lengthProperty(), targetLength, Interpolator.EASE_OUT))
            );
            passRateAnimation.playFromStart();
        }

        updateExamTypeRow(theoryStatsLabel, exams, ExamType.THEORY);
        updateExamTypeRow(firstAidStatsLabel, exams, ExamType.FIRST_AID);
        updateExamTypeRow(practicalStatsLabel, exams, ExamType.PRACTICAL);
    }

    private int countGraded(List<Exam> exams, ExamType type) {
        int count = 0;
        for (Exam ex : exams) {
            if (ex.getExamType() == type && (ex.getStatus() == ExamStatus.PASSED || ex.getStatus() == ExamStatus.FAILED)) {
                count++;
            }
        }
        return count;
    }

    private void updateExamTypeRow(Label target, List<Exam> exams, ExamType type) {
        if (target == null) {
            return;
        }
        int passed = 0;
        int graded = 0;
        for (Exam ex : exams) {
            if (ex.getExamType() == type) {
                if (ex.getStatus() == ExamStatus.PASSED) {
                    passed++;
                    graded++;
                } else if (ex.getStatus() == ExamStatus.FAILED) {
                    graded++;
                }
            }
        }
        if (graded == 0) {
            target.setText("0 / 0 (—)");
        } else {
            double pct = passed * 100.0 / graded;
            target.setText(passed + " / " + graded + " (" + Math.round(pct) + "%)");
        }
    }

    private void renderInstructorBreakdown(List<Lesson> periodLessons, List<Exam> periodExams) {
        if (instructorListContainer == null) {
            return;
        }
        instructorListContainer.getChildren().clear();

        List<Instructor> visibleInstructors = new ArrayList<>();
        if (scopedInstructorId != null) {
            for (Instructor i : allInstructors) {
                if (i.getInstructorId() == scopedInstructorId) {
                    visibleInstructors.add(i);
                }
            }
        } else {
            visibleInstructors.addAll(allInstructors);
        }

        if (instructorCountChipLabel != null) {
            instructorCountChipLabel.setText(visibleInstructors.size() + " instruktora");
        }

        if (visibleInstructors.isEmpty()) {
            Label empty = new Label("Nema evidentiranih instruktora u bazi podataka.");
            empty.getStyleClass().add("empty-state-label");
            instructorListContainer.getChildren().add(empty);
            return;
        }

        visibleInstructors.sort(Comparator.comparing(i -> safeText(i.getFirstName()) + " " + safeText(i.getLastName())));

        int index = 0;
        for (Instructor instr : visibleInstructors) {
            if (index >= 5) {
                break;
            }
            int instrId = instr.getInstructorId();
            int activeCand = 0;
            for (Candidate c : allCandidates) {
                if (c.getInstructorId() == instrId && c.getTrainingStatus() == TrainingStatus.ACTIVE) {
                    activeCand++;
                }
            }
            int doneLessons = 0;
            for (Lesson l : periodLessons) {
                if (l.getInstructorId() == instrId && l.getLessonStatus() == LessonStatus.COMPLETED) {
                    doneLessons++;
                }
            }
            int passed = 0;
            int graded = 0;
            for (Exam ex : periodExams) {
                if (ex.getInstructorId() == instrId) {
                    if (ex.getStatus() == ExamStatus.PASSED) {
                        passed++;
                        graded++;
                    } else if (ex.getStatus() == ExamStatus.FAILED) {
                        graded++;
                    }
                }
            }
            double rate = graded > 0 ? (passed * 100.0 / graded) : 0.0;

            VBox card = new VBox(8);
            card.getStyleClass().add("instructor-row-card");

            HBox top = new HBox(10);
            top.setAlignment(Pos.CENTER_LEFT);

            StackPane avatar = new StackPane();
            avatar.getStyleClass().addAll("avatar-circle", AVATAR_CLASSES[index % AVATAR_CLASSES.length]);
            Label initials = new Label(buildInitials(instr.getFirstName(), instr.getLastName()));
            initials.getStyleClass().add("avatar-text-light");
            avatar.getChildren().add(initials);

            VBox info = new VBox(2);
            HBox.setHgrow(info, Priority.ALWAYS);
            Label name = new Label(safeText(instr.getFirstName()) + " " + safeText(instr.getLastName()));
            name.getStyleClass().add("instructor-name");
            Label meta = new Label(activeCand + " aktivnih kandidata · " + doneLessons + " održanih časova");
            meta.getStyleClass().add("instructor-meta");
            info.getChildren().addAll(name, meta);

            Label pill = new Label(graded > 0 ? Math.round(rate) + "%" : "— %");
            pill.getStyleClass().add("instructor-rate-pill");

            top.getChildren().addAll(avatar, info, pill);

            ProgressBar bar = new ProgressBar(graded > 0 ? rate / 100.0 : 0.0);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.getStyleClass().add("stat-progress");

            card.getChildren().addAll(top, bar);
            instructorListContainer.getChildren().add(card);
            index++;
        }
    }

    private void renderFinancialBreakdown(List<Payment> periodPayments, BigDecimal totalContracted, BigDecimal periodCollected) {
        BigDecimal allCollected = BigDecimal.ZERO;
        for (Payment p : allPayments) {
            if (p.getAmount() != null) {
                allCollected = allCollected.add(p.getAmount());
            }
        }
        BigDecimal remaining = totalContracted.subtract(allCollected);
        if (remaining.compareTo(BigDecimal.ZERO) < 0) {
            remaining = BigDecimal.ZERO;
        }
        double collectionRatio = totalContracted.compareTo(BigDecimal.ZERO) > 0
                ? Math.min(1.0, allCollected.doubleValue() / totalContracted.doubleValue())
                : 0.0;

        if (collectionRateChipLabel != null) {
            collectionRateChipLabel.setText(formatPercent(collectionRatio * 100.0) + " naplaćeno");
        }
        if (contractedAmountLabel != null) contractedAmountLabel.setText(formatMoney(totalContracted));
        if (collectedAmountLabel != null) collectedAmountLabel.setText(formatMoney(allCollected));
        if (remainingAmountLabel != null) remainingAmountLabel.setText(formatMoney(remaining));
        if (collectionProgressBar != null) collectionProgressBar.setProgress(collectionRatio);

        BigDecimal cashSum = BigDecimal.ZERO;
        BigDecimal bankSum = BigDecimal.ZERO;
        BigDecimal cardSum = BigDecimal.ZERO;
        int cashCount = 0;
        int bankCount = 0;
        int cardCount = 0;

        for (Payment p : periodPayments) {
            BigDecimal amt = p.getAmount() != null ? p.getAmount() : BigDecimal.ZERO;
            String desc = p.getDescription() != null ? p.getDescription().toLowerCase(BS_LOCALE) : "";
            if (desc.contains("žir") || desc.contains("zir") || desc.contains("bank") || desc.contains("racun") || desc.contains("račun") || desc.contains("transakc")) {
                bankSum = bankSum.add(amt);
                bankCount++;
            } else if (desc.contains("kart") || desc.contains("card") || desc.contains("pos")) {
                cardSum = cardSum.add(amt);
                cardCount++;
            } else {
                cashSum = cashSum.add(amt);
                cashCount++;
            }
        }

        double denom = periodCollected.compareTo(BigDecimal.ZERO) > 0 ? periodCollected.doubleValue() : 1.0;

        if (cashCountLabel != null) cashCountLabel.setText(cashCount + " uplata");
        if (cashAmountLabel != null) cashAmountLabel.setText(formatMoney(cashSum));
        if (cashProgressBar != null) cashProgressBar.setProgress(periodCollected.compareTo(BigDecimal.ZERO) > 0 ? cashSum.doubleValue() / denom : 0.0);

        if (bankCountLabel != null) bankCountLabel.setText(bankCount + " uplata");
        if (bankAmountLabel != null) bankAmountLabel.setText(formatMoney(bankSum));
        if (bankProgressBar != null) bankProgressBar.setProgress(periodCollected.compareTo(BigDecimal.ZERO) > 0 ? bankSum.doubleValue() / denom : 0.0);

        if (cardCountLabel != null) cardCountLabel.setText(cardCount + " uplata");
        if (cardAmountLabel != null) cardAmountLabel.setText(formatMoney(cardSum));
        if (cardProgressBar != null) cardProgressBar.setProgress(periodCollected.compareTo(BigDecimal.ZERO) > 0 ? cardSum.doubleValue() / denom : 0.0);
    }

    private String periodLabelText() {
        return switch (activePeriod) {
            case THIS_MONTH -> "Ovaj mjesec";
            case LAST_3_MONTHS -> "Zadnja 3 mjeseca";
            case THIS_YEAR -> "Ova godina";
            case ALL_TIME -> "Ukupno svih vremena";
        };
    }

    private String formatMoney(BigDecimal value) {
        BigDecimal safe = value != null ? value : BigDecimal.ZERO;
        NumberFormat nf = NumberFormat.getNumberInstance(BS_LOCALE);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return nf.format(safe) + " KM";
    }

    private String formatShortMoney(BigDecimal value) {
        BigDecimal rounded = value.setScale(0, RoundingMode.HALF_UP);
        return rounded.toPlainString() + " KM";
    }

    private String formatPercent(double value) {
        NumberFormat nf = NumberFormat.getNumberInstance(BS_LOCALE);
        nf.setMinimumFractionDigits(1);
        nf.setMaximumFractionDigits(1);
        return nf.format(value) + "%";
    }

    private String buildInitials(String first, String last) {
        String a = first != null && !first.isBlank() ? first.trim().substring(0, 1) : "";
        String b = last != null && !last.isBlank() ? last.trim().substring(0, 1) : "";
        String res = (a + b).toUpperCase(BS_LOCALE);
        return res.isEmpty() ? "?" : res;
    }

    private String safeText(String value) {
        return value == null ? "" : value.trim();
    }

    private void applyRoundedClip(Region region, double arc) {
        if (region == null) {
            return;
        }
        Rectangle clip = new Rectangle();
        clip.setArcWidth(arc);
        clip.setArcHeight(arc);
        clip.widthProperty().bind(region.widthProperty());
        clip.heightProperty().bind(region.heightProperty());
        region.setClip(clip);
    }

    @FXML
    private void selectThisMonth() {
        activePeriod = PeriodFilter.THIS_MONTH;
        setActivePeriodPill(periodMonthButton);
        renderStatistics();
    }

    @FXML
    private void selectLast3Months() {
        activePeriod = PeriodFilter.LAST_3_MONTHS;
        setActivePeriodPill(periodQuarterButton);
        renderStatistics();
    }

    @FXML
    private void selectThisYear() {
        activePeriod = PeriodFilter.THIS_YEAR;
        setActivePeriodPill(periodYearButton);
        renderStatistics();
    }

    @FXML
    private void selectAllTime() {
        activePeriod = PeriodFilter.ALL_TIME;
        setActivePeriodPill(periodAllButton);
        renderStatistics();
    }

    private void setActivePeriodPill(Button activeButton) {
        for (Button btn : List.of(periodMonthButton, periodQuarterButton, periodYearButton, periodAllButton)) {
            if (btn != null) {
                btn.getStyleClass().remove("period-pill-active");
            }
        }
        if (activeButton != null && !activeButton.getStyleClass().contains("period-pill-active")) {
            activeButton.getStyleClass().add("period-pill-active");
        }
    }

    private void playHeroAmbientGlow() {
        if (heroAmbientOrb == null) {
            return;
        }
        if (heroAmbientTimeline != null) {
            heroAmbientTimeline.stop();
        }
        heroAmbientTimeline = new Timeline(
                new KeyFrame(
                        Duration.ZERO,
                        new KeyValue(heroAmbientOrb.translateXProperty(), -20.0, Interpolator.EASE_BOTH),
                        new KeyValue(heroAmbientOrb.opacityProperty(), 0.45, Interpolator.EASE_BOTH)
                ),
                new KeyFrame(
                        Duration.seconds(4.5),
                        new KeyValue(heroAmbientOrb.translateXProperty(), 360.0, Interpolator.EASE_BOTH),
                        new KeyValue(heroAmbientOrb.opacityProperty(), 0.85, Interpolator.EASE_BOTH)
                )
        );
        heroAmbientTimeline.setAutoReverse(true);
        heroAmbientTimeline.setCycleCount(Animation.INDEFINITE);
        heroAmbientTimeline.play();
    }

    private void configureHoverInteractions() {
        for (StackPane card : List.of(kpiRevenueCard, kpiCandidatesCard, kpiLessonsCard, kpiPassRateCard)) {
            if (card != null) {
                attachHoverLift(card, "kpi-card-hover", -4.0, 1.015);
            }
        }
        for (VBox bento : List.of(revenueChartCard, examChartCard, instructorSectionCard, financialSectionCard)) {
            if (bento != null) {
                attachHoverLift(bento, "bento-card-hover", -3.0, 1.005);
            }
        }
    }

    private void attachHoverLift(Region node, String hoverClass, double liftY, double scaleTo) {
        node.setOnMouseEntered(event -> {
            if (!node.getStyleClass().contains(hoverClass)) {
                node.getStyleClass().add(hoverClass);
            }
            TranslateTransition lift = new TranslateTransition(Duration.millis(170), node);
            lift.setToY(liftY);
            lift.setInterpolator(Interpolator.EASE_OUT);

            ScaleTransition scale = new ScaleTransition(Duration.millis(170), node);
            scale.setToX(scaleTo);
            scale.setToY(scaleTo);
            scale.setInterpolator(Interpolator.EASE_OUT);

            new ParallelTransition(lift, scale).play();
        });
        node.setOnMouseExited(event -> {
            node.getStyleClass().remove(hoverClass);
            TranslateTransition lift = new TranslateTransition(Duration.millis(170), node);
            lift.setToY(0.0);
            lift.setInterpolator(Interpolator.EASE_OUT);

            ScaleTransition scale = new ScaleTransition(Duration.millis(170), node);
            scale.setToX(1.0);
            scale.setToY(1.0);
            scale.setInterpolator(Interpolator.EASE_OUT);

            new ParallelTransition(lift, scale).play();
        });
    }

    private void playEntranceAnimations() {
        List<Node> nodes = new ArrayList<>();
        if (heroBannerCard != null) nodes.add(heroBannerCard);
        if (kpiRevenueCard != null) nodes.add(kpiRevenueCard);
        if (kpiCandidatesCard != null) nodes.add(kpiCandidatesCard);
        if (kpiLessonsCard != null) nodes.add(kpiLessonsCard);
        if (kpiPassRateCard != null) nodes.add(kpiPassRateCard);
        if (chartsRow != null) nodes.add(chartsRow);
        if (bottomRow != null) nodes.add(bottomRow);

        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            node.setOpacity(0.0);
            node.setTranslateY(16.0);

            FadeTransition fade = new FadeTransition(Duration.millis(290), node);
            fade.setFromValue(0.0);
            fade.setToValue(1.0);
            fade.setInterpolator(Interpolator.EASE_OUT);

            TranslateTransition slide = new TranslateTransition(Duration.millis(290), node);
            slide.setFromY(16.0);
            slide.setToY(0.0);
            slide.setInterpolator(Interpolator.EASE_OUT);

            ParallelTransition intro = new ParallelTransition(fade, slide);
            intro.setDelay(Duration.millis(i * 48L));
            intro.play();
        }
    }
}
