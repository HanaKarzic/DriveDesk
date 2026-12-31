package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.model.Exam;
import ba.unze.drivedesk.drivedesk.model.ExamStatus;
import ba.unze.drivedesk.drivedesk.model.ExamType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InstruktorDashboardControllerTest {

    @Test
    void showsOnlyDatedScheduledExamsFromTodayInChronologicalOrder() {
        LocalDate today = LocalDate.of(2026, 12, 31);
        List<Exam> exams = List.of(
                exam(1, LocalDateTime.of(2027, 1, 2, 9, 0), ExamStatus.SCHEDULED),
                exam(2, LocalDateTime.of(2026, 12, 30, 9, 0), ExamStatus.SCHEDULED),
                exam(3, LocalDateTime.of(2026, 12, 31, 8, 0), ExamStatus.SCHEDULED),
                exam(4, null, ExamStatus.SCHEDULED),
                exam(5, LocalDateTime.of(2027, 1, 1, 9, 0), ExamStatus.PASSED)
        );

        List<Integer> ids = InstruktorDashboardController.upcomingScheduledExams(exams, today).stream()
                .map(Exam::getExamId)
                .toList();

        assertEquals(List.of(3, 1), ids);
    }

    private static Exam exam(int id, LocalDateTime date, ExamStatus status) {
        return new Exam(id, 1, 1, ExamType.THEORY, date, status, null);
    }
}