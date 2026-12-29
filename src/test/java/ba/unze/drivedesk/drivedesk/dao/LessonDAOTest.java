
package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.database.DatabaseConnection;
import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.LessonType;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class LessonDAOTest {

    private final LessonDAO lessonDAO = new MySQLLessonDAO();

    @Test
    void shouldFindExistingLessons() {

        List<Lesson> lessons = lessonDAO.findAll();

        assertFalse(
                lessons.isEmpty(),
                "Barem jedan čas treba postojati u bazi."
        );

        Lesson firstLesson = lessons.get(0);

        Optional<Lesson> found =
                lessonDAO.findById(firstLesson.getLessonId());

        assertTrue(found.isPresent());

        assertFalse(
                lessonDAO.findByCandidateId(firstLesson.getCandidateId())
                        .isEmpty()
        );

        assertFalse(
                lessonDAO.findByInstructorId(firstLesson.getInstructorId())
                        .isEmpty()
        );

        System.out.println("Pronađeno časova: " + lessons.size());
    }

    @Test
    void shouldPerformLessonCrudOperations() throws SQLException {

        int[] relatedIds = findExistingRelatedIds();

        assertNotNull(
                relatedIds,
                "Nije pronađen postojeći čas za preuzimanje povezanih ID-eva."
        );

        Lesson lesson = new Lesson(
                0,
                relatedIds[0],
                relatedIds[1],
                relatedIds[2],
                LocalDateTime.now().plusDays(30).withNano(0),
                LessonType.PRACTICAL,
                LessonStatus.SCHEDULED
        );

        lesson.setDurationMinutes(60);
        lesson.setVehicle("Test vozilo");
        lesson.setNotes("DD44 test");

        int lessonId = 0;

        try {
            lessonId = lessonDAO.insert(lesson);
            final int insertedLessonId = lessonId;
            assertTrue(lessonId > 0);
            assertEquals(lessonId, lesson.getLessonId());

            Optional<Lesson> found = lessonDAO.findById(lessonId);

            assertTrue(found.isPresent());
            assertEquals(Integer.valueOf(60), found.get().getDurationMinutes());
            assertEquals("Test vozilo", found.get().getVehicle());
            assertEquals("DD44 test", found.get().getNotes());
            assertEquals(
                    LessonType.PRACTICAL,
                    found.get().getLessonType()
            );

            assertTrue(
                    lessonDAO.findByCandidateId(lesson.getCandidateId())
                            .stream()
                            .anyMatch(l -> l.getLessonId() == insertedLessonId)
            );

            assertTrue(
                    lessonDAO.findByInstructorId(lesson.getInstructorId())
                            .stream()
                            .anyMatch(l -> l.getLessonId() == insertedLessonId)
            );
            assertTrue(lessonDAO.findByInstructorId(lesson.getInstructorId()).stream()
                    .allMatch(l -> l.getInstructorId() == lesson.getInstructorId()));

            // Simulacija postojeceg admin editora koji ne salje dodatne detalje.
            Lesson updatedCore = new Lesson(
                    lessonId, lesson.getCandidateId(), lesson.getInstructorId(), lesson.getCategoryId(),
                    lesson.getLessonDate(), lesson.getLessonType(), LessonStatus.COMPLETED);
            assertTrue(lessonDAO.update(updatedCore));

            Optional<Lesson> updated = lessonDAO.findById(lessonId);

            assertTrue(updated.isPresent());
            assertEquals(Integer.valueOf(60), updated.get().getDurationMinutes());
            assertEquals("Test vozilo", updated.get().getVehicle());
            assertEquals("DD44 test", updated.get().getNotes());
            assertEquals(
                    LessonStatus.COMPLETED,
                    updated.get().getLessonStatus()
            );

            assertTrue(lessonDAO.deleteById(lessonId));

            lessonId = 0;

            assertTrue(lessonDAO.findById(lesson.getLessonId()).isEmpty());

            System.out.println("Lesson CRUD test uspješan!");

        } finally {

            if (lessonId > 0) {
                lessonDAO.deleteById(lessonId);
            }
        }
    }

    private int[] findExistingRelatedIds() throws SQLException {

        String sql =
                "SELECT candidate_id, instructor_id, category_id " +
                        "FROM lessons LIMIT 1";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                return new int[]{
                        resultSet.getInt("candidate_id"),
                        resultSet.getInt("instructor_id"),
                        resultSet.getInt("category_id")
                };
            }

            return null;
        }
    }
}
