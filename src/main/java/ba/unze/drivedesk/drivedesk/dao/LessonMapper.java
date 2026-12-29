
package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.LessonType;

import java.sql.ResultSet;
import java.sql.SQLException;


public class LessonMapper {

    private LessonMapper() {
    }

    public static Lesson map(ResultSet resultSet) throws SQLException {

        Lesson lesson = new Lesson();

        lesson.setLessonId(resultSet.getInt("lesson_id"));
        lesson.setCandidateId(resultSet.getInt("candidate_id"));
        lesson.setInstructorId(resultSet.getInt("instructor_id"));
        lesson.setCategoryId(resultSet.getInt("category_id"));

        lesson.setLessonDate(
                resultSet.getObject("lesson_date", java.time.LocalDateTime.class)
        );

        lesson.setLessonType(
                LessonType.valueOf(resultSet.getString("lesson_type"))
        );

        lesson.setLessonStatus(
                LessonStatus.valueOf(resultSet.getString("lesson_status"))
        );

        lesson.setDurationMinutes(resultSet.getObject("duration_minutes", Integer.class));
        lesson.setVehicle(resultSet.getString("vehicle"));
        lesson.setNotes(resultSet.getString("notes"));

        return lesson;
    }
}
