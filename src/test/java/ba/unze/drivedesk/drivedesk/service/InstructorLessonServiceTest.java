package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLLessonDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.LessonType;
import ba.unze.drivedesk.drivedesk.model.User;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class InstructorLessonServiceTest {

    private final InstructorLessonService service = new InstructorLessonService();

    @Test
    void shouldRejectRequestWithoutInstructorSession() {
        User previous = UserSession.getCurrentUser();
        try {
            UserSession.clear();
            assertThrows(IllegalStateException.class, service::loadOverview);
            assertThrows(IllegalStateException.class, () -> service.save(new Lesson()));
        } finally {
            UserSession.setCurrentUser(previous);
        }
    }

    @Test
    void shouldScopeLessonsToCurrentInstructor() {
        var lessonDAO = new MySQLLessonDAO();
        var instructors = new MySQLInstructorDAO().findAll().stream()
                .filter(Instructor::isActive).toList();
        assumeTrue(instructors.size() >= 2, "Test zahtijeva dva aktivna instruktora.");
        User previous = UserSession.getCurrentUser();

        try {
            for (Instructor instructor : instructors) {
                UserSession.setCurrentUser(sessionFor(instructor));
                Set<Integer> expected = lessonDAO.findByInstructorId(instructor.getInstructorId()).stream()
                        .map(Lesson::getLessonId).collect(Collectors.toSet());

                var overview = service.loadOverview();
                assertEquals(expected, overview.lessons().stream()
                        .map(e -> e.lesson().getLessonId()).collect(Collectors.toSet()));
                assertTrue(overview.lessons().stream().allMatch(
                        e -> e.lesson().getInstructorId() == instructor.getInstructorId()));
                assertTrue(overview.activeCandidates().stream().allMatch(
                        c -> c.getInstructorId() == instructor.getInstructorId() && !c.isArchived()));
            }
        } finally {
            UserSession.setCurrentUser(previous);
        }
    }

    @Test
    void shouldRejectNewLessonForAnotherInstructorsCandidate() {
        var instructors = new MySQLInstructorDAO().findAll().stream()
                .filter(Instructor::isActive).toList();
        assumeTrue(!instructors.isEmpty(), "Potreban je aktivan instruktor.");
        Instructor instructor = instructors.get(0);
        Candidate other = new MySQLCandidateDAO().findAll().stream()
                .filter(c -> c.getInstructorId() != instructor.getInstructorId())
                .findFirst().orElse(null);
        assumeTrue(other != null, "Potreban je kandidat drugog instruktora.");
        User previous = UserSession.getCurrentUser();

        try {
            UserSession.setCurrentUser(sessionFor(instructor));
            assertThrows(IllegalArgumentException.class,
                    () -> service.categoriesFor(other.getCandidateId()));

            Lesson lesson = new Lesson(0, other.getCandidateId(), instructor.getInstructorId(),
                    1, LocalDateTime.now().plusDays(1), LessonType.PRACTICAL, LessonStatus.SCHEDULED);
            lesson.setDurationMinutes(60);
            assertThrows(IllegalArgumentException.class, () -> service.save(lesson));
        } finally {
            UserSession.setCurrentUser(previous);
        }
    }

    private User sessionFor(Instructor instructor) {
        User user = new User();
        user.setUserId(instructor.getUserId());
        user.setRoleName("EMPLOYEE");
        user.setActive(true);
        return user;
    }
}
