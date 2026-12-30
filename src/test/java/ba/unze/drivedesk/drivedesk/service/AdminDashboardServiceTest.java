package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.dao.ExamDAO.CategoryOption;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.LessonType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static ba.unze.drivedesk.drivedesk.service.AdminDashboardService.SearchKind.*;

class AdminDashboardServiceTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 29);

    @Test
    void shouldShowOnlyPracticalLessonsForSelectedDateInTimeOrder() {
        Candidate candidate = candidate(1, "Amina", "Čengić", "0000000000001", false);
        Instructor instructor = instructor(2, "Emir", "Hadžić");
        Lesson first = lesson(1, TODAY, 9, LessonType.PRACTICAL, LessonStatus.COMPLETED);
        first.setVehicle("Test vozilo");
        Lesson last = lesson(2, TODAY, 11, LessonType.PRACTICAL, LessonStatus.SCHEDULED);
        Lesson cancelled = lesson(3, TODAY, 12, LessonType.PRACTICAL, LessonStatus.CANCELLED);
        Lesson theory = lesson(4, TODAY, 10, LessonType.THEORY, LessonStatus.SCHEDULED);
        Lesson tomorrow = lesson(5, TODAY.plusDays(1), 8, LessonType.PRACTICAL, LessonStatus.SCHEDULED);

        var result = AdminDashboardService.dayOverview(TODAY, TODAY,
                List.of(last, tomorrow, theory, cancelled, first), List.of(candidate), List.of(instructor),
                List.of(new CategoryOption(3, "B", "B kategorija")));

        assertEquals(List.of(1, 2, 3),
                result.drivingLessons().stream().map(r -> r.lesson().getLessonId()).toList());
        var row = result.drivingLessons().get(0);
        assertEquals("Amina Čengić", row.candidateName());
        assertEquals("Emir Hadžić", row.instructorName());
        assertEquals("B", row.categoryCode());
        assertEquals("Test vozilo", row.lesson().getVehicle());
        // Kartica "Casovi danas" ukljucuje i teoriju, ali ne otkazane termine.
        assertEquals(2L, result.scheduledToday());
        assertEquals(1L, result.completedToday());
    }

    @Test
    void shouldUseSelectedDateWithoutChangingActualTodayCounter() {
        Lesson today = lesson(1, TODAY, 9, LessonType.PRACTICAL, LessonStatus.COMPLETED);
        Lesson tomorrow = lesson(2, TODAY.plusDays(1), 11, LessonType.PRACTICAL, LessonStatus.SCHEDULED);
        var selected = AdminDashboardService.dayOverview(TODAY.plusDays(1), TODAY, List.of(today, tomorrow),
                List.of(), List.of(), List.of());
        assertEquals(1, selected.drivingLessons().size());
        assertEquals(2, selected.drivingLessons().get(0).lesson().getLessonId());
        assertEquals(0L, selected.scheduledToday());
        assertEquals(1L, selected.completedToday());
    }

    @Test
    void shouldReturnEmptyListWhenNoDrivingLessonsOnDate() {
        Lesson theory = lesson(1, TODAY, 10, LessonType.THEORY, LessonStatus.SCHEDULED);
        var result = AdminDashboardService.dayOverview(TODAY, TODAY,
                List.of(theory), List.of(), List.of(), List.of());
        assertTrue(result.drivingLessons().isEmpty());
        assertEquals(1L, result.scheduledToday());
    }

    @Test
    void shouldSearchCandidatesInstructorsAndLessonDates() {
        Candidate candidate = candidate(1, "Amina", "Čengić", "0000000000001", true);
        Instructor instructor = instructor(2, "Emir", "Hadžić");
        instructor.setEmail("emir@example.test");
        Lesson lesson = lesson(1, TODAY, 11, LessonType.PRACTICAL, LessonStatus.SCHEDULED);
        List<CategoryOption> categories = List.of(new CategoryOption(3, "B", "B kategorija"));

        var byName = AdminDashboardService.searchData("AMINA CENGIC", List.of(lesson),
                List.of(candidate), List.of(instructor), categories);
        assertTrue(byName.hits().stream().anyMatch(h -> h.kind() == CANDIDATE
                && h.archived() && "0000000000001".equals(h.filterText())));
        assertTrue(byName.hits().stream().anyMatch(h -> h.kind() == LESSON && TODAY.equals(h.date())));

        var byJmbg = AdminDashboardService.searchData("0000000000001", List.of(lesson),
                List.of(candidate), List.of(instructor), categories);
        assertEquals(CANDIDATE, byJmbg.hits().get(0).kind());

        var byEmail = AdminDashboardService.searchData("emir@example.test", List.of(lesson),
                List.of(candidate), List.of(instructor), categories);
        assertEquals(INSTRUCTOR, byEmail.hits().get(0).kind());
        assertEquals("Emir Hadžić", byEmail.hits().get(0).filterText());

        var byDate = AdminDashboardService.searchData("29.12.2026", List.of(lesson),
                List.of(candidate), List.of(instructor), categories);
        assertEquals(LESSON, byDate.hits().get(0).kind());
        assertEquals(TODAY, byDate.hits().get(0).date());

        var byCombinedQuery = AdminDashboardService.searchData("Amina 29.12.2026", List.of(lesson),
                List.of(candidate), List.of(instructor), categories);
        assertEquals(1, byCombinedQuery.total());
        assertEquals(LESSON, byCombinedQuery.hits().get(0).kind());
    }

    @Test
    void shouldLimitResultsPerKindAndHandleEmptyOrUnmatchedQuery() {
        List<Candidate> candidates = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            candidates.add(candidate(i, "Test", "Kandidat " + i, String.valueOf(i), false));
        }
        var found = AdminDashboardService.searchData("test", List.of(), candidates, List.of(), List.of());
        assertEquals(8, found.total());
        assertEquals(5, found.hits().size());
        assertTrue(AdminDashboardService.searchData("nema rezultata", List.of(), candidates,
                List.of(), List.of()).hits().isEmpty());
        assertTrue(AdminDashboardService.searchData(" ", List.of(), candidates,
                List.of(), List.of()).hits().isEmpty());
    }

    private static Candidate candidate(int id, String first, String last, String jmbg, boolean archived) {
        Candidate candidate = new Candidate();
        candidate.setCandidateId(id);
        candidate.setFirstName(first);
        candidate.setLastName(last);
        candidate.setJmbg(jmbg);
        candidate.setArchived(archived);
        return candidate;
    }

    private static Instructor instructor(int id, String first, String last) {
        Instructor instructor = new Instructor();
        instructor.setInstructorId(id);
        instructor.setFirstName(first);
        instructor.setLastName(last);
        instructor.setActive(true);
        return instructor;
    }

    private static Lesson lesson(int id, LocalDate date, int hour, LessonType type, LessonStatus status) {
        return new Lesson(id, 1, 2, 3, date.atTime(hour, 0), type, status);
    }
}
