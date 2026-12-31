package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLExamDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLLessonDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLPaymentDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLVehicleDAO;
import ba.unze.drivedesk.drivedesk.dao.ExamDAO.CategoryOption;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Exam;
import ba.unze.drivedesk.drivedesk.model.ExamStatus;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.LessonType;
import ba.unze.drivedesk.drivedesk.model.Payment;
import ba.unze.drivedesk.drivedesk.model.TrainingStatus;
import ba.unze.drivedesk.drivedesk.model.Vehicle;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.stream.Collectors;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Podaci potrebni iskljucivo za pocetnu stranicu administratora. */
public class AdminDashboardService {
    private static final int RESULTS_PER_KIND = 5;
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy. HH:mm");
    private static final DateTimeFormatter SIMPLE_DATE = DateTimeFormatter.ofPattern("d.M.yyyy");

    public record LessonRow(Lesson lesson, String candidateName, String instructorName, String categoryCode) {}

    public record DayOverview(List<LessonRow> drivingLessons, long scheduledToday, long completedToday) {}

    public record MonthlyMetric(YearMonth month, long lessons, BigDecimal revenue) {}

    public record DashboardReminder(String title, String detail) {}

    public record DashboardSummary(long activeCandidates, long lessonsToday, long examsThisWeek,
                                   BigDecimal monthlyRevenue, List<MonthlyMetric> monthlyMetrics,
                                   long passedExams, long failedExams, long scheduledExams,
                                   List<DashboardReminder> reminders) {}

    public enum SearchKind { CANDIDATE, INSTRUCTOR, LESSON }

    public record SearchHit(SearchKind kind, String description, String filterText,
                            boolean archived, LocalDate date) {}

    public record SearchResults(List<SearchHit> hits, int total) {}

    // Koristimo postojeci DAO sloj, bez novih SQL upita i migracija.
    private final MySQLLessonDAO lessonDAO = new MySQLLessonDAO();
    private final MySQLCandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final MySQLInstructorDAO instructorDAO = new MySQLInstructorDAO();
    private final MySQLExamDAO examDAO = new MySQLExamDAO();
    private final MySQLPaymentDAO paymentDAO = new MySQLPaymentDAO();
    private final MySQLVehicleDAO vehicleDAO = new MySQLVehicleDAO();

    public DashboardSummary loadDashboard(LocalDate today) {
        List<Vehicle> vehicles;
        try {
            vehicles = vehicleDAO.findAll();
        } catch (RuntimeException exception) {
            vehicles = List.of();
        }
        return summarize(today, candidateDAO.findAll(), lessonDAO.findAll(), examDAO.findAll(),
                paymentDAO.findAll(), vehicles);
    }

    static DashboardSummary summarize(LocalDate today, List<Candidate> candidates, List<Lesson> lessons,
                                      List<Exam> exams, List<Payment> payments, List<Vehicle> vehicles) {
        LocalDate reference = today == null ? LocalDate.now() : today;
        YearMonth currentMonth = YearMonth.from(reference);
        LocalDate weekStart = reference.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(6);
        List<Candidate> safeCandidates = candidates == null ? List.of() : candidates;
        List<Lesson> safeLessons = lessons == null ? List.of() : lessons;
        List<Exam> safeExams = exams == null ? List.of() : exams;
        List<Payment> safePayments = payments == null ? List.of() : payments;
        List<Vehicle> safeVehicles = vehicles == null ? List.of() : vehicles;

        long activeCandidates = safeCandidates.stream()
                .filter(c -> !c.isArchived() && c.getTrainingStatus() == TrainingStatus.ACTIVE).count();
        long lessonsToday = safeLessons.stream()
                .filter(l -> l.getLessonDate() != null && l.getLessonDate().toLocalDate().equals(reference))
                .filter(l -> l.getLessonStatus() != LessonStatus.CANCELLED).count();
        long examsThisWeek = safeExams.stream()
                .filter(e -> e.getExamDate() != null)
                .filter(e -> !e.getExamDate().toLocalDate().isBefore(weekStart)
                        && !e.getExamDate().toLocalDate().isAfter(weekEnd)).count();
        BigDecimal monthlyRevenue = safePayments.stream()
                .filter(p -> p.getPaymentDate() != null && YearMonth.from(p.getPaymentDate()).equals(currentMonth))
                .map(Payment::getAmount).filter(amount -> amount != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<MonthlyMetric> metrics = new ArrayList<>();
        for (int offset = 5; offset >= 0; offset--) {
            YearMonth month = currentMonth.minusMonths(offset);
            long monthLessons = safeLessons.stream()
                    .filter(l -> l.getLessonDate() != null && YearMonth.from(l.getLessonDate()).equals(month))
                    .filter(l -> l.getLessonStatus() != LessonStatus.CANCELLED).count();
            BigDecimal monthRevenue = safePayments.stream()
                    .filter(p -> p.getPaymentDate() != null && YearMonth.from(p.getPaymentDate()).equals(month))
                    .map(Payment::getAmount).filter(amount -> amount != null)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            metrics.add(new MonthlyMetric(month, monthLessons, monthRevenue));
        }

        long passed = safeExams.stream().filter(e -> e.getStatus() == ExamStatus.PASSED).count();
        long failed = safeExams.stream().filter(e -> e.getStatus() == ExamStatus.FAILED).count();
        long scheduled = safeExams.stream().filter(e -> e.getStatus() == ExamStatus.SCHEDULED).count();
        List<DashboardReminder> reminders = new ArrayList<>();
        safeExams.stream()
                .filter(e -> e.getStatus() == ExamStatus.SCHEDULED && e.getExamDate() != null)
                .filter(e -> !e.getExamDate().toLocalDate().isBefore(reference)
                        && !e.getExamDate().toLocalDate().isAfter(reference.plusDays(7)))
                .sorted(Comparator.comparing(Exam::getExamDate))
                .forEach(e -> reminders.add(new DashboardReminder(
                        "Predstojeći ispit", safe(e.getCandidateName(), "Kandidat") + " • "
                        + e.getExamDate().format(DATE_TIME))));
        safeVehicles.stream()
                .filter(v -> v.getRegistrationExpiry() != null)
                .filter(v -> {
                    long days = java.time.temporal.ChronoUnit.DAYS.between(reference, v.getRegistrationExpiry());
                    return days >= 0 && days <= 30;
                })
                .sorted(Comparator.comparing(Vehicle::getRegistrationExpiry))
                .forEach(v -> reminders.add(new DashboardReminder(
                        "Registracija ističe", v.getDisplayName() + " • " + safe(v.getPlate(), "bez tablica")
                                + " • " + v.getRegistrationExpiry().format(DateTimeFormatter.ofPattern("dd.MM.yyyy.")))));
        return new DashboardSummary(activeCandidates, lessonsToday, examsThisWeek, monthlyRevenue,
                List.copyOf(metrics), passed, failed, scheduled, List.copyOf(reminders));
    }

    private static String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    public DayOverview loadDay(LocalDate selectedDate) {
        return dayOverview(selectedDate, LocalDate.now(), lessonDAO.findAll(),
                candidateDAO.findAll(), instructorDAO.findAll(), examDAO.findAllCategories());
    }

    public SearchResults search(String query) {
        if (normalize(query).isBlank()) return new SearchResults(List.of(), 0);
        return searchData(query, lessonDAO.findAll(), candidateDAO.findAll(),
                instructorDAO.findAll(), examDAO.findAllCategories());
    }

    // Paketne metode imaju samo poslovnu logiku i mogu se testirati bez MySQL-a.
    static DayOverview dayOverview(LocalDate selectedDate, LocalDate today,
                                   List<Lesson> lessons, List<Candidate> candidates,
                                   List<Instructor> instructors, List<CategoryOption> categories) {
        List<Lesson> selected = lessons.stream()
                .filter(l -> l.getLessonDate().toLocalDate().equals(selectedDate))
                .filter(l -> l.getLessonType() == LessonType.PRACTICAL)
                .toList();
        List<LessonRow> rows = resolveRows(selected, candidates, instructors, categories);
        long scheduled = lessons.stream()
                .filter(l -> l.getLessonDate().toLocalDate().equals(today))
                .filter(l -> l.getLessonStatus() == LessonStatus.SCHEDULED)
                .count();
        long completed = lessons.stream()
                .filter(l -> l.getLessonDate().toLocalDate().equals(today))
                .filter(l -> l.getLessonStatus() == LessonStatus.COMPLETED)
                .count();
        return new DayOverview(rows, scheduled, completed);
    }

    private static List<LessonRow> resolveRows(List<Lesson> lessons,
                                                List<Candidate> candidates,
                                                List<Instructor> instructors,
                                                List<CategoryOption> categories) {
        Map<Integer, String> candidateNames = new HashMap<>();
        candidates.forEach(c -> candidateNames.put(c.getCandidateId(), candidateName(c)));
        Map<Integer, String> instructorNames = new HashMap<>();
        instructors.forEach(i -> instructorNames.put(i.getInstructorId(), instructorName(i)));
        Map<Integer, String> codes = new HashMap<>();
        categories.forEach(c -> codes.put(c.categoryId(), c.categoryCode()));

        return lessons.stream()
                .sorted(Comparator.comparing(Lesson::getLessonDate).thenComparingInt(Lesson::getLessonId))
                .map(l -> new LessonRow(l,
                        candidateNames.getOrDefault(l.getCandidateId(), "Nepoznat kandidat"),
                        instructorNames.getOrDefault(l.getInstructorId(), "Nepoznat instruktor"),
                        codes.getOrDefault(l.getCategoryId(), "—")))
                .toList();
    }

    static SearchResults searchData(String query, List<Lesson> lessons,
                                    List<Candidate> candidates, List<Instructor> instructors,
                                    List<CategoryOption> categories) {
        String term = normalize(query);
        if (term.isBlank()) return new SearchResults(List.of(), 0);

        List<SearchHit> candidateHits = candidates.stream()
                .filter(c -> matches(term, candidateName(c),
                        c.getLastName() + " " + c.getFirstName(), c.getJmbg()))
                .sorted(Comparator.comparing(AdminDashboardService::candidateName))
                .map(c -> new SearchHit(SearchKind.CANDIDATE,
                        "Kandidat · " + candidateName(c) + (c.isArchived() ? " (arhiviran)" : ""),
                        c.getJmbg(), c.isArchived(), null))
                .toList();

        List<SearchHit> instructorHits = instructors.stream()
                .filter(i -> matches(term, instructorName(i),
                        i.getLastName() + " " + i.getFirstName(), i.getPhone(), i.getEmail()))
                .sorted(Comparator.comparing(AdminDashboardService::instructorName))
                .map(i -> new SearchHit(SearchKind.INSTRUCTOR,
                        "Instruktor · " + instructorName(i) + (i.isActive() ? "" : " (neaktivan)"),
                        instructorName(i), false, null))
                .toList();

        List<SearchHit> lessonHits = resolveRows(lessons, candidates, instructors, categories).stream()
                .filter(row -> {
                    Lesson lesson = row.lesson();
                    return matches(term, row.candidateName(), row.instructorName(), row.categoryCode(),
                            lesson.getLessonDate().format(DATE_TIME),
                            lesson.getLessonDate().toLocalDate().format(SIMPLE_DATE),
                            lesson.getLessonDate().toLocalDate().toString(),
                            typeText(lesson.getLessonType()), statusText(lesson.getLessonStatus()),
                            lesson.getVehicle());
                })
                .map(row -> new SearchHit(SearchKind.LESSON,
                        "Termin · " + row.lesson().getLessonDate().format(DATE_TIME)
                                + " · " + row.candidateName()
                                + " · " + row.instructorName()
                                + " · " + typeText(row.lesson().getLessonType())
                                + " · " + statusText(row.lesson().getLessonStatus()),
                        row.candidateName(), false, row.lesson().getLessonDate().toLocalDate()))
                .toList();

        List<SearchHit> limited = new ArrayList<>();
        limited.addAll(candidateHits.stream().limit(RESULTS_PER_KIND).toList());
        limited.addAll(instructorHits.stream().limit(RESULTS_PER_KIND).toList());
        limited.addAll(lessonHits.stream().limit(RESULTS_PER_KIND).toList());
        return new SearchResults(List.copyOf(limited),
                candidateHits.size() + instructorHits.size() + lessonHits.size());
    }

    public static String typeText(LessonType type) {
        return type == LessonType.PRACTICAL ? "Vožnja" : "Teorija";
    }

    public static String statusText(LessonStatus status) {
        return switch (status) {
            case SCHEDULED -> "Zakazan";
            case COMPLETED -> "Održan";
            case CANCELLED -> "Otkazan";
        };
    }

    private static String candidateName(Candidate candidate) {
        return candidate.getFirstName() + " " + candidate.getLastName();
    }

    private static String instructorName(Instructor instructor) {
        return instructor.getFirstName() + " " + instructor.getLastName();
    }

    private static boolean matches(String term, String... values) {
        String searchable = Arrays.stream(values).map(AdminDashboardService::normalize)
                .collect(Collectors.joining(" "));
        return Arrays.stream(term.split("\\s+")).allMatch(searchable::contains);
    }

    private static String normalize(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd');
    }
}
