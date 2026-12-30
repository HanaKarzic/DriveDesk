package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLExamDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLLessonDAO;
import ba.unze.drivedesk.drivedesk.dao.ExamDAO.CategoryOption;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.LessonType;

import java.text.Normalizer;
import java.time.LocalDate;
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

    public enum SearchKind { CANDIDATE, INSTRUCTOR, LESSON }

    public record SearchHit(SearchKind kind, String description, String filterText,
                            boolean archived, LocalDate date) {}

    public record SearchResults(List<SearchHit> hits, int total) {}

    // Koristimo postojeci DAO sloj, bez novih SQL upita i migracija.
    private final MySQLLessonDAO lessonDAO = new MySQLLessonDAO();
    private final MySQLCandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final MySQLInstructorDAO instructorDAO = new MySQLInstructorDAO();
    private final MySQLExamDAO examDAO = new MySQLExamDAO();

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
