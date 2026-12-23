
package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Exam;
import ba.unze.drivedesk.drivedesk.model.ExamStatus;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.Payment;
import ba.unze.drivedesk.drivedesk.model.TrainingStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.math.RoundingMode;
public class StatisticsService {

    public enum TimePeriod {
        THIS_MONTH,
        ALL_TIME
    }
    private BigDecimal money(BigDecimal amount) {
        if (amount == null) {
            return new BigDecimal("0.00");
        }

        return amount.setScale(2, RoundingMode.HALF_UP);
    }
    public StatisticsSnapshot calculate(
            List<Candidate> candidates,
            List<Instructor> instructors,
            List<Lesson> lessons,
            List<Payment> payments,
            List<Exam> exams,
            TimePeriod period,
            Integer instructorId,
            LocalDate referenceDate
    ) {
        Objects.requireNonNull(period, "Period ne smije biti null.");

        LocalDate reference = referenceDate == null
                ? LocalDate.now()
                : referenceDate;

        List<Candidate> safeCandidates = safeList(candidates);
        List<Instructor> safeInstructors = safeList(instructors);
        List<Lesson> safeLessons = safeList(lessons);
        List<Payment> safePayments = safeList(payments);
        List<Exam> safeExams = safeList(exams);

        Predicate<Candidate> candidateScope = candidate ->
                instructorId == null
                        || candidate.getInstructorId() == instructorId;

        List<Candidate> scopedCandidates = safeCandidates.stream()
                .filter(candidateScope)
                .toList();

        Set<Integer> scopedCandidateIds = scopedCandidates.stream()
                .map(Candidate::getCandidateId)
                .collect(Collectors.toSet());

        Predicate<Lesson> lessonScope = lesson ->
                instructorId == null
                        || lesson.getInstructorId() == instructorId;

        List<Lesson> scopedLessons = safeLessons.stream()
                .filter(lessonScope)
                .toList();

        Predicate<Exam> examScope = exam ->
                instructorId == null
                        || exam.getInstructorId() == instructorId;

        List<Exam> scopedExams = safeExams.stream()
                .filter(examScope)
                .toList();

        List<Payment> scopedPayments = safePayments.stream()
                .filter(payment ->
                        instructorId == null
                                || scopedCandidateIds.contains(payment.getCandidateId()))
                .toList();

        LocalDate periodStart = periodStart(period, reference);

        BigDecimal currentRevenue = sumPayments(
                scopedPayments,
                payment -> isInRange(
                        payment.getPaymentDate(),
                        periodStart,
                        reference
                )
        );

        BigDecimal previousRevenue = period == TimePeriod.THIS_MONTH
                ? sumPayments(
                scopedPayments,
                payment -> isInRange(
                        payment.getPaymentDate(),
                        YearMonth.from(reference).minusMonths(1).atDay(1),
                        YearMonth.from(reference).minusMonths(1).atEndOfMonth()
                )
        )
                : money(BigDecimal.ZERO);

        double revenueTrend = previousRevenue.compareTo(BigDecimal.ZERO) == 0
                ? 0.0
                : currentRevenue.subtract(previousRevenue)
                .divide(previousRevenue, 8, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .doubleValue();

        long activeCandidates = scopedCandidates.stream()
                .filter(candidate ->
                        candidate.getTrainingStatus() == TrainingStatus.ACTIVE)
                .count();

        long completedCandidates = scopedCandidates.stream()
                .filter(candidate ->
                        candidate.getTrainingStatus() == TrainingStatus.COMPLETED)
                .count();

        long completedLessons = scopedLessons.stream()
                .filter(lesson ->
                        lesson.getLessonStatus() == LessonStatus.COMPLETED)
                .filter(lesson ->
                        isInRange(lesson.getLessonDate(),
                                periodStart, reference))
                .count();

        List<Exam> periodExams = scopedExams.stream()
                .filter(exam ->
                        isInRange(exam.getExamDate(), periodStart, reference))
                .toList();

        double passRate = calculatePassRate(periodExams);

        BigDecimal contractedTuition = scopedCandidates.stream()
                .map(Candidate::getTotalPrice)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        contractedTuition = money(contractedTuition);

        BigDecimal collectedPayments = sumPayments(
                scopedPayments,
                payment -> true
        );

        FinancialSummary financialSummary = new FinancialSummary(
                contractedTuition,
                collectedPayments,
                money(contractedTuition.subtract(collectedPayments))
        );

        List<Instructor> scopedInstructors = safeInstructors.stream()
                .filter(instructor ->
                        instructorId == null
                                || instructor.getInstructorId() == instructorId)
                .toList();

        List<InstructorPerformance> performances =
                calculateInstructorPerformances(
                        scopedInstructors,
                        scopedCandidates,
                        scopedLessons,
                        scopedPayments,
                        scopedExams
                );

        return new StatisticsSnapshot(
                currentRevenue,
                previousRevenue,
                revenueTrend,
                scopedCandidates.size(),
                activeCandidates,
                completedCandidates,
                completedLessons,
                passRate,
                performances,
                financialSummary
        );
    }

    private LocalDate periodStart(TimePeriod period, LocalDate reference) {
        return switch (period) {
            case THIS_MONTH -> reference.withDayOfMonth(1);
            case ALL_TIME -> LocalDate.of(1, 1, 1);
        };
    }

    private boolean isInRange(
            LocalDateTime dateTime,
            LocalDate start,
            LocalDate end
    ) {
        if (dateTime == null) {
            return false;
        }

        LocalDate date = dateTime.toLocalDate();

        return !date.isBefore(start) && !date.isAfter(end);
    }

    private BigDecimal sumPayments(
            List<Payment> payments,
            Predicate<Payment> condition
    ) {
        BigDecimal total = payments.stream()
                .filter(condition)
                .map(Payment::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return money(total);
    }

    private double calculatePassRate(List<Exam> exams) {
        long passed = exams.stream()
                .filter(exam -> exam.getStatus() == ExamStatus.PASSED)
                .count();

        long failed = exams.stream()
                .filter(exam -> exam.getStatus() == ExamStatus.FAILED)
                .count();

        long evaluated = passed + failed;

        if (evaluated == 0) {
            return 0.0;
        }

        return (passed * 100.0) / evaluated;
    }

    private List<InstructorPerformance> calculateInstructorPerformances(
            List<Instructor> instructors,
            List<Candidate> candidates,
            List<Lesson> lessons,
            List<Payment> payments,
            List<Exam> exams
    ) {
        List<InstructorPerformance> result = new ArrayList<>();

        for (Instructor instructor : instructors) {
            int id = instructor.getInstructorId();

            List<Candidate> instructorCandidates = candidates.stream()
                    .filter(candidate -> candidate.getInstructorId() == id)
                    .toList();

            Set<Integer> candidateIds = instructorCandidates.stream()
                    .map(Candidate::getCandidateId)
                    .collect(Collectors.toSet());

            List<Lesson> instructorLessons = lessons.stream()
                    .filter(lesson -> lesson.getInstructorId() == id)
                    .toList();

            List<Exam> instructorExams = exams.stream()
                    .filter(exam -> exam.getInstructorId() == id)
                    .toList();

            List<Payment> instructorPayments = payments.stream()
                    .filter(payment ->
                            candidateIds.contains(payment.getCandidateId()))
                    .toList();

            long completedLessons = instructorLessons.stream()
                    .filter(lesson ->
                            lesson.getLessonStatus() == LessonStatus.COMPLETED)
                    .count();

            BigDecimal revenue = sumPayments(
                    instructorPayments,
                    payment -> true
            );

            result.add(new InstructorPerformance(
                    id,
                    instructor.getFirstName() + " " + instructor.getLastName(),
                    instructorCandidates.size(),
                    completedLessons,
                    calculatePassRate(instructorExams),
                    revenue
            ));
        }

        return Collections.unmodifiableList(result);
    }

    private <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }

    public static class StatisticsSnapshot {

        public final BigDecimal totalRevenue;
        public final BigDecimal previousPeriodRevenue;
        public final double revenueTrendPercent;
        public final long totalCandidatesCount;
        public final long activeCandidatesCount;
        public final long completedCandidatesCount;
        public final long completedLessonsCount;
        public final double examPassRatePercent;
        public final List<InstructorPerformance> instructorPerformances;
        public final FinancialSummary financialSummary;

        public StatisticsSnapshot(
                BigDecimal totalRevenue,
                BigDecimal previousPeriodRevenue,
                double revenueTrendPercent,
                long totalCandidatesCount,
                long activeCandidatesCount,
                long completedCandidatesCount,
                long completedLessonsCount,
                double examPassRatePercent,
                List<InstructorPerformance> instructorPerformances,
                FinancialSummary financialSummary
        ) {
            this.totalRevenue = totalRevenue;
            this.previousPeriodRevenue = previousPeriodRevenue;
            this.revenueTrendPercent = revenueTrendPercent;
            this.totalCandidatesCount = totalCandidatesCount;
            this.activeCandidatesCount = activeCandidatesCount;
            this.completedCandidatesCount = completedCandidatesCount;
            this.completedLessonsCount = completedLessonsCount;
            this.examPassRatePercent = examPassRatePercent;
            this.instructorPerformances = instructorPerformances;
            this.financialSummary = financialSummary;
        }

        public BigDecimal totalRevenue() { return totalRevenue; }
        public BigDecimal previousPeriodRevenue() { return previousPeriodRevenue; }
        public double revenueTrendPercent() { return revenueTrendPercent; }
        public long totalCandidatesCount() { return totalCandidatesCount; }
        public long activeCandidatesCount() { return activeCandidatesCount; }
        public long completedCandidatesCount() { return completedCandidatesCount; }
        public long completedLessonsCount() { return completedLessonsCount; }
        public double examPassRatePercent() { return examPassRatePercent; }

        public List<InstructorPerformance> instructorPerformances() {
            return instructorPerformances;
        }

        public FinancialSummary financialSummary() {
            return financialSummary;
        }
    }

    public static class FinancialSummary {

        public final BigDecimal totalContractedTuition;
        public final BigDecimal totalCollected;
        public final BigDecimal remainingDebt;
        public FinancialSummary(
                BigDecimal totalContractedTuition,
                BigDecimal totalCollected,
                BigDecimal remainingDebt
        ) {
            this.totalContractedTuition = totalContractedTuition;
            this.totalCollected = totalCollected;
            this.remainingDebt = remainingDebt;
        }

        public BigDecimal totalContractedTuition() {
            return totalContractedTuition;
        }

        public BigDecimal totalCollected() {
            return totalCollected;
        }

        public BigDecimal remainingDebt() {
            return remainingDebt;
        }
    }

    public static class InstructorPerformance {

        public final int instructorId;
        public final String instructorName;
        public final long candidateCount;
        public final long completedLessonsCount;
        public final double examPassRatePercent;
        public final BigDecimal totalRevenue;
        public InstructorPerformance(
                int instructorId,
                String instructorName,
                long candidateCount,
                long completedLessonsCount,
                double examPassRatePercent,
                BigDecimal totalRevenue
        ) {
            this.instructorId = instructorId;
            this.instructorName = instructorName;
            this.candidateCount = candidateCount;
            this.completedLessonsCount = completedLessonsCount;
            this.examPassRatePercent = examPassRatePercent;
            this.totalRevenue = totalRevenue;
        }

        public int instructorId() { return instructorId; }
        public String instructorName() { return instructorName; }
        public long candidateCount() { return candidateCount; }
        public long completedLessonsCount() { return completedLessonsCount; }
        public double examPassRatePercent() { return examPassRatePercent; }
        public BigDecimal totalRevenue() {
            return totalRevenue;
        }    }
}
