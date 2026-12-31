package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.model.Exam;
import ba.unze.drivedesk.drivedesk.model.ExamStatus;
import ba.unze.drivedesk.drivedesk.model.ExamType;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatisticsControllerTest {

    @Test
    void summarizesFirstAidOutcomesFromExamRecords() {
        List<Exam> exams = List.of(
                exam(1, ExamType.FIRST_AID, ExamStatus.PASSED),
                exam(2, ExamType.FIRST_AID, ExamStatus.FAILED),
                exam(3, ExamType.FIRST_AID, ExamStatus.SCHEDULED),
                exam(4, ExamType.FIRST_AID, ExamStatus.POSTPONED),
                exam(5, ExamType.THEORY, ExamStatus.PASSED)
        );

        StatisticsController.ExamOutcomeCounts counts = StatisticsController.summarizeExamOutcomes(exams, ExamType.FIRST_AID);

        assertEquals(1, counts.passed());
        assertEquals(1, counts.failed());
        assertEquals(2, counts.inProgress());
        assertEquals(1, StatisticsController.summarizeExamOutcomes(exams, ExamType.THEORY).passed());
    }

    private static Exam exam(int id, ExamType type, ExamStatus status) {
        return new Exam(id, 1, 1, type, LocalDateTime.of(2026, 12, 31, 10, 0), status, null);
    }
}