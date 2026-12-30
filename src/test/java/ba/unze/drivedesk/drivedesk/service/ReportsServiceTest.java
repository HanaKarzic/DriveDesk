package ba.unze.drivedesk.drivedesk.service;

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
import ba.unze.drivedesk.drivedesk.service.ReportsService.ReportPeriod;
import ba.unze.drivedesk.drivedesk.service.ReportsService.ReportSnapshot;
import ba.unze.drivedesk.drivedesk.util.ReportPdfGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReportsServiceTest {

    private ReportsService reportsService;
    private List<Instructor> instructors;
    private List<Candidate> candidates;
    private List<Payment> payments;
    private List<Lesson> lessons;
    private List<Exam> exams;

    @BeforeEach
    void setUp() {
        reportsService = new ReportsService();
        instructors = List.of(
                new Instructor(1, 10, "Amir", "Hadžić", "061-100-100", "amir@drivedesk.ba"),
                new Instructor(2, 11, "Lejla", "Kovačević", "061-200-200", "lejla@drivedesk.ba")
        );

        candidates = List.of(
                candidate(101, 1, "Emina", "Babić", new BigDecimal("1500.00")),
                candidate(102, 2, "Kenan", "Sarić", new BigDecimal("1200.00"))
        );

        payments = List.of(
                payment(1, 101, "Emina Babić", new BigDecimal("1000.00"), LocalDateTime.now().minusDays(2), "Prva rata"),
                payment(2, 102, "Kenan Sarić", new BigDecimal("1200.00"), LocalDateTime.now().minusDays(5), "Uplata u cijelosti")
        );

        lessons = List.of(
                new Lesson(1, 101, 1, 1, LocalDateTime.now().minusDays(1), LessonType.PRACTICAL, LessonStatus.COMPLETED),
                new Lesson(2, 101, 1, 1, LocalDateTime.now().plusDays(1), LessonType.THEORY, LessonStatus.SCHEDULED),
                new Lesson(3, 102, 2, 1, LocalDateTime.now().minusDays(3), LessonType.PRACTICAL, LessonStatus.CANCELLED)
        );

        Exam e1 = new Exam(1, 101, 1, ExamType.THEORY, LocalDateTime.now().minusDays(4), ExamStatus.PASSED, new BigDecimal("114"));
        e1.setInstructorId(1);
        e1.setCandidateName("Emina Babić");
        e1.setCategoryCode("B");

        Exam e2 = new Exam(2, 102, 1, ExamType.PRACTICAL, LocalDateTime.now().minusDays(1), ExamStatus.FAILED, new BigDecimal("0"));
        e2.setInstructorId(2);
        e2.setCandidateName("Kenan Sarić");
        e2.setCategoryCode("B");

        exams = List.of(e1, e2);
    }

    @Test
    void shouldAggregateFinanceReportAndRespectInstructorScope() {
        ReportSnapshot adminSnapshot = reportsService.buildFinanceReport(
                candidates, payments, instructors, null, ReportPeriod.ALL, "");
        assertEquals(2, adminSnapshot.rows().size());
        assertEquals("2700.00 KM", adminSnapshot.kpis().get(0).value());
        assertEquals("2200.00 KM", adminSnapshot.kpis().get(1).value());
        assertEquals("500.00 KM", adminSnapshot.kpis().get(2).value());

        ReportSnapshot instSnapshot = reportsService.buildFinanceReport(
                candidates, payments, instructors, 1, ReportPeriod.ALL, "");
        assertEquals(1, instSnapshot.rows().size());
        assertEquals("1500.00 KM", instSnapshot.kpis().get(0).value());
        assertEquals("1000.00 KM", instSnapshot.kpis().get(1).value());
        assertEquals("500.00 KM", instSnapshot.kpis().get(2).value());
        assertTrue(instSnapshot.scopeLabel().contains("Amir Hadžić"));
    }

    @Test
    void shouldAggregateWorkloadAndExamsReports() {
        ReportSnapshot workload = reportsService.buildWorkloadReport(
                candidates, lessons, instructors, 1, ReportPeriod.ALL, "");
        assertEquals(2, workload.rows().size());
        assertEquals("2", workload.kpis().get(0).value());
        assertEquals("1", workload.kpis().get(1).value());
        assertEquals("1", workload.kpis().get(2).value());

        ReportSnapshot examReport = reportsService.buildExamsReport(
                exams, instructors, null, ReportPeriod.ALL, "");
        assertEquals(2, examReport.rows().size());
        assertEquals("50.0 %", examReport.kpis().get(3).value());
    }

    @Test
    void shouldAggregateCandidatesAndInstructorsReports() {
        ReportSnapshot candReport = reportsService.buildCandidatesReport(
                candidates, payments, instructors, null, ReportPeriod.ALL, "");
        assertEquals(2, candReport.rows().size());
        assertEquals("2", candReport.kpis().get(0).value());
        assertEquals("2", candReport.kpis().get(1).value());

        ReportSnapshot instReport = reportsService.buildInstructorsReport(
                instructors, candidates, lessons, exams, null, ReportPeriod.ALL, "");
        assertEquals(2, instReport.rows().size());
        assertEquals("2", instReport.kpis().get(0).value());
        assertEquals("2", instReport.kpis().get(1).value());
        assertEquals("1", instReport.kpis().get(2).value());
        assertEquals("50.0 %", instReport.kpis().get(3).value());
    }

    @Test
    void shouldKeepArchivedCandidatesOutOfActiveCount() {
        candidates.get(0).setArchived(true);
        ReportSnapshot snapshot = reportsService.buildCandidatesReport(
                candidates, payments, instructors, null, ReportPeriod.ALL, "");
        assertEquals("1", snapshot.kpis().get(1).value());
        assertTrue(snapshot.rows().stream().anyMatch(row -> row.col4().startsWith("Arhiviran")));
    }

    @Test
    void shouldExportValidPdfAndCsv(@TempDir Path tempDir) throws IOException {
        ReportSnapshot snapshot = reportsService.buildFinanceReport(
                candidates, payments, instructors, null, ReportPeriod.ALL, "");

        byte[] pdfBytes = reportsService.buildPdfBytes(snapshot, "Admin Test");
        assertTrue(pdfBytes.length > 500);
        String extracted = ReportPdfGenerator.extractText(pdfBytes);
        assertTrue(extracted.contains("Emina") || extracted.contains("Finansijski"));

        Path csvFile = tempDir.resolve("izvjestaj.csv");
        reportsService.exportCsv(snapshot, "Admin Test", csvFile);
        String csvContent = Files.readString(csvFile, StandardCharsets.UTF_8);
        assertTrue(csvContent.startsWith("\uFEFF"));
        assertTrue(csvContent.contains("Emina Babić"));
        assertTrue(csvContent.contains("1000.00 KM"));
    }

    private Candidate candidate(int id, int instId, String first, String last, BigDecimal price) {
        return new Candidate(id, instId, first, last, "0101000123456",
                LocalDate.of(2002, 1, 1), "Zenica", "061-000-000", "k@drivedesk.ba",
                TrainingStatus.ACTIVE, price, LocalDateTime.now().minusMonths(1));
    }

    private Payment payment(int id, int candId, String candName, BigDecimal amount, LocalDateTime date, String desc) {
        Payment p = new Payment();
        p.setPaymentId(id);
        p.setCandidateId(candId);
        p.setCandidateName(candName);
        p.setAmount(amount);
        p.setPaymentDate(date);
        p.setDescription(desc);
        return p;
    }
}
