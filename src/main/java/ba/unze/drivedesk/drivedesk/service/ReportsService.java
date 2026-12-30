package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Exam;
import ba.unze.drivedesk.drivedesk.model.ExamStatus;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.LessonType;
import ba.unze.drivedesk.drivedesk.model.Payment;
import ba.unze.drivedesk.drivedesk.model.TrainingStatus;
import ba.unze.drivedesk.drivedesk.util.ReportPdfGenerator;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Servis za agregaciju finansijskih, radnih i ispitnih izvještaja
 * (prilagođeno za administratora i instruktora) te izvoz u PDF (PDFBox) i CSV.
 */
public class ReportsService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy. HH:mm");

    public enum ReportPeriod {
        ALL("Svi periodi"),
        THIS_MONTH("Ovaj mjesec"),
        LAST_30_DAYS("Zadnjih 30 dana"),
        THIS_YEAR("Ova godina");

        private final String label;

        ReportPeriod(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public enum ReportTab {
        FINANCE("Finansijski izvještaj"),
        CANDIDATES("Kandidati"),
        INSTRUCTORS("Instruktori"),
        WORKLOAD("Rad i evidencija časova"),
        EXAMS("Ispiti i uspješnost");

        private final String label;

        ReportTab(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    public record KpiMetric(String label, String value, String note) {
    }

    public record ReportTableRow(String col1, String col2, String col3, String col4, String col5, String col6) {
    }

    public record ReportSnapshot(
            ReportTab tab,
            String title,
            String subtitle,
            String periodLabel,
            String scopeLabel,
            List<KpiMetric> kpis,
            List<String> headers,
            List<ReportTableRow> rows,
            String summaryFooter
    ) {
    }

    public ReportSnapshot buildFinanceReport(List<Candidate> allCandidates,
                                             List<Payment> allPayments,
                                             List<Instructor> instructors,
                                             Integer instructorIdFilter,
                                             ReportPeriod period,
                                             String searchQuery) {
        LocalDate fromDate = resolveFromDate(period);
        Map<Integer, String> instructorNames = buildInstructorNameMap(instructors);

        List<Candidate> scopedCandidates = allCandidates.stream()
                .filter(c -> instructorIdFilter == null || c.getInstructorId() == instructorIdFilter)
                .toList();
        Set<Integer> scopedCandIds = scopedCandidates.stream()
                .map(Candidate::getCandidateId)
                .collect(Collectors.toSet());
        Map<Integer, Candidate> candById = new HashMap<>();
        for (Candidate c : scopedCandidates) {
            candById.put(c.getCandidateId(), c);
        }

        List<Payment> scopedPayments = allPayments.stream()
                .filter(p -> scopedCandIds.contains(p.getCandidateId()))
                .filter(p -> fromDate == null || (p.getPaymentDate() != null && !p.getPaymentDate().toLocalDate().isBefore(fromDate)))
                .toList();

        BigDecimal totalContracted = BigDecimal.ZERO;
        for (Candidate c : scopedCandidates) {
            if (c.getTotalPrice() != null) {
                totalContracted = totalContracted.add(c.getTotalPrice());
            }
        }

        BigDecimal totalCollectedAllTime = BigDecimal.ZERO;
        Map<Integer, BigDecimal> paidByCandAllTime = new HashMap<>();
        for (Payment p : allPayments) {
            if (scopedCandIds.contains(p.getCandidateId()) && p.getAmount() != null) {
                totalCollectedAllTime = totalCollectedAllTime.add(p.getAmount());
                paidByCandAllTime.merge(p.getCandidateId(), p.getAmount(), BigDecimal::add);
            }
        }

        BigDecimal periodCollected = BigDecimal.ZERO;
        for (Payment p : scopedPayments) {
            if (p.getAmount() != null) {
                periodCollected = periodCollected.add(p.getAmount());
            }
        }

        BigDecimal totalDebt = totalContracted.subtract(totalCollectedAllTime);
        if (totalDebt.compareTo(BigDecimal.ZERO) < 0) {
            totalDebt = BigDecimal.ZERO;
        }

        BigDecimal collectionRate = totalContracted.compareTo(BigDecimal.ZERO) > 0
                ? totalCollectedAllTime.multiply(BigDecimal.valueOf(100))
                .divide(totalContracted, 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        String q = normalize(searchQuery);
        List<ReportTableRow> rows = new ArrayList<>();
        for (Payment p : scopedPayments) {
            Candidate c = candById.get(p.getCandidateId());
            String candName = (p.getCandidateName() != null && !p.getCandidateName().isBlank())
                    ? p.getCandidateName()
                    : (c != null ? fullName(c) : "Kandidat #" + p.getCandidateId());
            String instName = c != null ? instructorNames.getOrDefault(c.getInstructorId(), "—") : "—";
            String desc = p.getDescription() != null && !p.getDescription().isBlank() ? p.getDescription() : "Uplata obuke";
            String dateStr = p.getPaymentDate() != null ? p.getPaymentDate().format(DT_FMT) : "—";
            BigDecimal candPrice = (c != null && c.getTotalPrice() != null) ? c.getTotalPrice() : BigDecimal.ZERO;
            BigDecimal candPaid = paidByCandAllTime.getOrDefault(p.getCandidateId(), BigDecimal.ZERO);
            BigDecimal candDebt = candPrice.subtract(candPaid);
            if (candDebt.compareTo(BigDecimal.ZERO) < 0) {
                candDebt = BigDecimal.ZERO;
            }
            String statusText = candDebt.compareTo(BigDecimal.ZERO) == 0 ? "Isplaćeno" : "Preostalo " + formatMoney(candDebt);

            String haystack = (candName + " " + instName + " " + desc + " " + statusText).toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !haystack.contains(q)) {
                continue;
            }
            rows.add(new ReportTableRow(
                    dateStr,
                    candName,
                    instName,
                    desc,
                    formatMoney(p.getAmount()),
                    statusText
            ));
        }

        String scopeLabel = resolveScopeLabel(instructorIdFilter, instructorNames);
        List<KpiMetric> kpis = List.of(
                new KpiMetric("Ugovoreni prihod", formatMoney(totalContracted), scopedCandidates.size() + " kandidata"),
                new KpiMetric("Naplaćeno (period)", formatMoney(periodCollected), scopedPayments.size() + " transakcija"),
                new KpiMetric("Preostali dug", formatMoney(totalDebt), "Ukupno potraživanje"),
                new KpiMetric("Stopa naplate", collectionRate.toPlainString() + " %", "Od ukupno ugovorenog")
        );

        String footer = "Ukupno prikazanih uplata: " + rows.size()
                + "   |   Naplaćeno u periodu: " + formatMoney(periodCollected)
                + "   |   Preostalo potraživanje: " + formatMoney(totalDebt);

        return new ReportSnapshot(
                ReportTab.FINANCE,
                "Finansijski izvještaj autoškole",
                "Pregled naplate, transakcija i preostalih dugovanja kandidata",
                period.getLabel(),
                scopeLabel,
                kpis,
                List.of("Datum uplate", "Kandidat", "Instruktor", "Opis / Način", "Iznos", "Status duga"),
                rows,
                footer
        );
    }

    public ReportSnapshot buildWorkloadReport(List<Candidate> allCandidates,
                                              List<Lesson> allLessons,
                                              List<Instructor> instructors,
                                              Integer instructorIdFilter,
                                              ReportPeriod period,
                                              String searchQuery) {
        LocalDate fromDate = resolveFromDate(period);
        Map<Integer, String> instructorNames = buildInstructorNameMap(instructors);
        Map<Integer, Candidate> candById = new HashMap<>();
        for (Candidate c : allCandidates) {
            candById.put(c.getCandidateId(), c);
        }

        List<Lesson> scopedLessons = allLessons.stream()
                .filter(l -> instructorIdFilter == null || l.getInstructorId() == instructorIdFilter)
                .filter(l -> fromDate == null || (l.getLessonDate() != null && !l.getLessonDate().toLocalDate().isBefore(fromDate)))
                .toList();

        long completed = scopedLessons.stream().filter(l -> l.getLessonStatus() == LessonStatus.COMPLETED).count();
        long scheduled = scopedLessons.stream().filter(l -> l.getLessonStatus() == LessonStatus.SCHEDULED).count();
        long cancelled = scopedLessons.stream().filter(l -> l.getLessonStatus() == LessonStatus.CANCELLED).count();
        long practical = scopedLessons.stream().filter(l -> l.getLessonType() == LessonType.PRACTICAL).count();
        long theory = scopedLessons.stream().filter(l -> l.getLessonType() == LessonType.THEORY).count();

        String q = normalize(searchQuery);
        List<ReportTableRow> rows = new ArrayList<>();
        for (Lesson l : scopedLessons) {
            Candidate c = candById.get(l.getCandidateId());
            String candName = c != null ? fullName(c) : "Kandidat #" + l.getCandidateId();
            String instName = instructorNames.getOrDefault(l.getInstructorId(), "Instruktor #" + l.getInstructorId());
            String typeLabel = l.getLessonType() == LessonType.THEORY ? "Teorijski čas" : "Praktična vožnja";
            String statusLabel = switch (l.getLessonStatus() != null ? l.getLessonStatus() : LessonStatus.SCHEDULED) {
                case COMPLETED -> "Održan";
                case CANCELLED -> "Otkazan";
                default -> "Zakazan";
            };
            String dateStr = l.getLessonDate() != null ? l.getLessonDate().format(DT_FMT) : "—";
            String catStr = "Kat. #" + l.getCategoryId();

            String haystack = (candName + " " + instName + " " + typeLabel + " " + statusLabel).toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !haystack.contains(q)) {
                continue;
            }
            rows.add(new ReportTableRow(dateStr, candName, instName, typeLabel, catStr, statusLabel));
        }

        String scopeLabel = resolveScopeLabel(instructorIdFilter, instructorNames);
        List<KpiMetric> kpis = List.of(
                new KpiMetric("Ukupno časova", String.valueOf(scopedLessons.size()), theory + " teorija · " + practical + " vožnja"),
                new KpiMetric("Održano", String.valueOf(completed), "Realizovani termini"),
                new KpiMetric("Zakazano", String.valueOf(scheduled), "U planu održavanja"),
                new KpiMetric("Otkazano", String.valueOf(cancelled), "Evidentirana otkazivanja")
        );

        String footer = "Prikazano termina: " + rows.size()
                + "   |   Održano: " + completed
                + "   |   Zakazano: " + scheduled
                + "   |   Otkazano: " + cancelled;

        return new ReportSnapshot(
                ReportTab.WORKLOAD,
                "Izvještaj o radu i evidenciji časova",
                "Pregled realizovane teorijske i praktične nastave po instruktorima i kandidatima",
                period.getLabel(),
                scopeLabel,
                kpis,
                List.of("Datum i vrijeme", "Kandidat", "Instruktor", "Tip časa", "Kategorija", "Status"),
                rows,
                footer
        );
    }

    public ReportSnapshot buildExamsReport(List<Exam> allExams,
                                           List<Instructor> instructors,
                                           Integer instructorIdFilter,
                                           ReportPeriod period,
                                           String searchQuery) {
        LocalDate fromDate = resolveFromDate(period);
        Map<Integer, String> instructorNames = buildInstructorNameMap(instructors);

        List<Exam> scopedExams = allExams.stream()
                .filter(e -> instructorIdFilter == null || e.getInstructorId() == instructorIdFilter)
                .filter(e -> fromDate == null || (e.getExamDate() != null && !e.getExamDate().toLocalDate().isBefore(fromDate)))
                .toList();

        long passed = scopedExams.stream().filter(e -> e.getStatus() == ExamStatus.PASSED).count();
        long failed = scopedExams.stream().filter(e -> e.getStatus() == ExamStatus.FAILED).count();
        long scheduled = scopedExams.stream().filter(e -> e.getStatus() == ExamStatus.SCHEDULED).count();
        long decided = passed + failed;
        double passRate = decided > 0 ? (passed * 100.0) / decided : 0.0;

        String q = normalize(searchQuery);
        List<ReportTableRow> rows = new ArrayList<>();
        for (Exam e : scopedExams) {
            String candName = e.getCandidateName() != null && !e.getCandidateName().isBlank()
                    ? e.getCandidateName()
                    : "Kandidat #" + e.getCandidateId();
            String instName = e.getInstructorName() != null && !e.getInstructorName().isBlank()
                    ? e.getInstructorName()
                    : instructorNames.getOrDefault(e.getInstructorId(), "—");
            String typeLabel = e.getExamType() != null ? e.getExamType().getDisplayName() : "Ispit";
            String catLabel = e.getCategoryCode() != null && !e.getCategoryCode().isBlank() ? e.getCategoryCode() : "B";
            String dateStr = e.getExamDate() != null ? e.getExamDate().format(DT_FMT) : "Na čekanju";
            String resultLabel = switch (e.getStatus() != null ? e.getStatus() : ExamStatus.SCHEDULED) {
                case PASSED -> "Položio" + (e.getScore() != null ? " (" + e.getScore().stripTrailingZeros().toPlainString() + ")" : "");
                case FAILED -> "Nije položio" + (e.getScore() != null ? " (" + e.getScore().stripTrailingZeros().toPlainString() + ")" : "");
                case SCHEDULED -> "Zakazan";
                default -> String.valueOf(e.getStatus());
            };

            String haystack = (candName + " " + instName + " " + typeLabel + " " + catLabel + " " + resultLabel).toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !haystack.contains(q)) {
                continue;
            }
            rows.add(new ReportTableRow(dateStr, candName, instName, typeLabel, "Kat. " + catLabel, resultLabel));
        }

        String scopeLabel = resolveScopeLabel(instructorIdFilter, instructorNames);
        List<KpiMetric> kpis = List.of(
                new KpiMetric("Ukupno ispita", String.valueOf(scopedExams.size()), "Svi prijavljeni termini"),
                new KpiMetric("Položeno", String.valueOf(passed), "Uspješni izlasci"),
                new KpiMetric("Nije položio", String.valueOf(failed), "Za ponovni izlazak"),
                new KpiMetric("Prolaznost", String.format(Locale.US, "%.1f %%", passRate), scheduled + " zakazano")
        );

        String footer = "Prikazano ispita: " + rows.size()
                + "   |   Položeno: " + passed
                + "   |   Palo: " + failed
                + "   |   Prolaznost: " + String.format(Locale.US, "%.1f %%", passRate);

        return new ReportSnapshot(
                ReportTab.EXAMS,
                "Izvještaj o ispitima i prolaznosti",
                "Pregled rezultata teorijskih, praktičnih i ispita prve pomoći",
                period.getLabel(),
                scopeLabel,
                kpis,
                List.of("Termin ispita", "Kandidat", "Instruktor", "Vrsta ispita", "Kategorija", "Rezultat"),
                rows,
                footer
        );
    }

    public ReportSnapshot buildCandidatesReport(List<Candidate> allCandidates,
                                                 List<Payment> allPayments,
                                                 List<Instructor> instructors,
                                                 Integer instructorIdFilter,
                                                 ReportPeriod period,
                                                 String searchQuery) {
        LocalDate fromDate = resolveFromDate(period);
        Map<Integer, String> instructorNames = buildInstructorNameMap(instructors);

        Map<Integer, BigDecimal> paidByCand = new HashMap<>();
        for (Payment p : allPayments) {
            if (p.getAmount() != null) {
                paidByCand.merge(p.getCandidateId(), p.getAmount(), BigDecimal::add);
            }
        }

        List<Candidate> scoped = allCandidates.stream()
                .filter(c -> instructorIdFilter == null || c.getInstructorId() == instructorIdFilter)
                .filter(c -> fromDate == null || c.getCreatedAt() == null || !c.getCreatedAt().toLocalDate().isBefore(fromDate))
                .toList();

        long active = scoped.stream().filter(c -> !c.isArchived())
                .filter(c -> c.getTrainingStatus() == null || c.getTrainingStatus() == TrainingStatus.ACTIVE).count();
        long completed = scoped.stream().filter(c -> c.getTrainingStatus() == TrainingStatus.COMPLETED).count();
        long dropped = scoped.stream().filter(c -> c.getTrainingStatus() == TrainingStatus.DROPPED).count();

        String q = normalize(searchQuery);
        List<ReportTableRow> rows = new ArrayList<>();
        for (Candidate c : scoped) {
            String candName = fullName(c);
            String jmbg = c.getJmbg() != null ? c.getJmbg() : "—";
            String instName = instructorNames.getOrDefault(c.getInstructorId(), "—");
            String statusText = switch (c.getTrainingStatus() != null ? c.getTrainingStatus() : TrainingStatus.ACTIVE) {
                case COMPLETED -> "Završio obuku";
                case DROPPED -> "Odustao";
                default -> "Aktivan u obuci";
            };
            if (c.isArchived()) statusText = "Arhiviran (" + statusText + ")";
            BigDecimal price = c.getTotalPrice() != null ? c.getTotalPrice() : BigDecimal.ZERO;
            BigDecimal paid = paidByCand.getOrDefault(c.getCandidateId(), BigDecimal.ZERO);
            BigDecimal debt = price.subtract(paid);
            if (debt.compareTo(BigDecimal.ZERO) < 0) {
                debt = BigDecimal.ZERO;
            }
            String debtText = debt.compareTo(BigDecimal.ZERO) == 0 ? "Isplaćeno" : "Dug: " + formatMoney(debt);

            String haystack = (candName + " " + jmbg + " " + instName + " " + statusText + " " + debtText).toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !haystack.contains(q)) {
                continue;
            }
            rows.add(new ReportTableRow(candName, jmbg, instName, statusText, formatMoney(price), debtText));
        }

        String scopeLabel = resolveScopeLabel(instructorIdFilter, instructorNames);
        List<KpiMetric> kpis = List.of(
                new KpiMetric("Ukupno kandidata", String.valueOf(scoped.size()), "U odabranom opsegu"),
                new KpiMetric("Aktivni u obuci", String.valueOf(active), "Trenutno pohađaju"),
                new KpiMetric("Završili obuku", String.valueOf(completed), "Uspješno zaključeni"),
                new KpiMetric("Odustali", String.valueOf(dropped), "Prekinuta obuka")
        );

        String footer = "Prikazano kandidata: " + rows.size()
                + "   |   Aktivni: " + active
                + "   |   Završili: " + completed
                + "   |   Odustali: " + dropped;

        return new ReportSnapshot(
                ReportTab.CANDIDATES,
                "Izvještaj o kandidatima",
                "Pregled upisanih kandidata, dodijeljenih instruktora, statusa obuke i duga",
                period.getLabel(),
                scopeLabel,
                kpis,
                List.of("Kandidat", "JMBG", "Instruktor", "Status obuke", "Cijena obuke", "Status uplate"),
                rows,
                footer
        );
    }

    public ReportSnapshot buildInstructorsReport(List<Instructor> instructors,
                                                  List<Candidate> allCandidates,
                                                  List<Lesson> allLessons,
                                                  List<Exam> allExams,
                                                  Integer instructorIdFilter,
                                                  ReportPeriod period,
                                                  String searchQuery) {
        LocalDate fromDate = resolveFromDate(period);
        Map<Integer, String> instructorNames = buildInstructorNameMap(instructors);

        List<Instructor> scopedInstructors = instructors.stream()
                .filter(i -> instructorIdFilter == null || i.getInstructorId() == instructorIdFilter)
                .toList();

        long totalAssigned = 0;
        long totalCompletedLessons = 0;
        long totalPassedExams = 0;
        long totalFailedExams = 0;

        String q = normalize(searchQuery);
        List<ReportTableRow> rows = new ArrayList<>();
        for (Instructor inst : scopedInstructors) {
            int iid = inst.getInstructorId();
            String instName = instructorNames.getOrDefault(iid, "Instruktor #" + iid);
            long candCount = allCandidates.stream().filter(c -> c.getInstructorId() == iid).count();
            long doneLessons = allLessons.stream()
                    .filter(l -> l.getInstructorId() == iid)
                    .filter(l -> fromDate == null || (l.getLessonDate() != null && !l.getLessonDate().toLocalDate().isBefore(fromDate)))
                    .filter(l -> l.getLessonStatus() == LessonStatus.COMPLETED)
                    .count();
            long schedLessons = allLessons.stream()
                    .filter(l -> l.getInstructorId() == iid)
                    .filter(l -> fromDate == null || (l.getLessonDate() != null && !l.getLessonDate().toLocalDate().isBefore(fromDate)))
                    .filter(l -> l.getLessonStatus() == LessonStatus.SCHEDULED)
                    .count();
            long passed = allExams.stream()
                    .filter(e -> e.getInstructorId() == iid)
                    .filter(e -> fromDate == null || (e.getExamDate() != null && !e.getExamDate().toLocalDate().isBefore(fromDate)))
                    .filter(e -> e.getStatus() == ExamStatus.PASSED)
                    .count();
            long failed = allExams.stream()
                    .filter(e -> e.getInstructorId() == iid)
                    .filter(e -> fromDate == null || (e.getExamDate() != null && !e.getExamDate().toLocalDate().isBefore(fromDate)))
                    .filter(e -> e.getStatus() == ExamStatus.FAILED)
                    .count();
            long decided = passed + failed;
            double rate = decided > 0 ? (passed * 100.0) / decided : 0.0;

            totalAssigned += candCount;
            totalCompletedLessons += doneLessons;
            totalPassedExams += passed;
            totalFailedExams += failed;

            String haystack = (instName + " " + (inst.getEmail() != null ? inst.getEmail() : "")).toLowerCase(Locale.ROOT);
            if (!q.isEmpty() && !haystack.contains(q)) {
                continue;
            }
            rows.add(new ReportTableRow(
                    instName,
                    String.valueOf(candCount),
                    String.valueOf(doneLessons),
                    String.valueOf(schedLessons),
                    passed + " pol. / " + failed + " palo",
                    String.format(Locale.US, "%.1f %%", rate)
            ));
        }

        long allDecided = totalPassedExams + totalFailedExams;
        double avgRate = allDecided > 0 ? (totalPassedExams * 100.0) / allDecided : 0.0;
        String scopeLabel = resolveScopeLabel(instructorIdFilter, instructorNames);

        List<KpiMetric> kpis = List.of(
                new KpiMetric("Instruktori", String.valueOf(scopedInstructors.size()), "Aktivni profili"),
                new KpiMetric("Dodijeljeni kandidati", String.valueOf(totalAssigned), "Ukupno zaduženja"),
                new KpiMetric("Održani časovi", String.valueOf(totalCompletedLessons), "Realizovana nastava"),
                new KpiMetric("Prosječna prolaznost", String.format(Locale.US, "%.1f %%", avgRate), totalPassedExams + " položenih ispita")
        );

        String footer = "Prikazano instruktora: " + rows.size()
                + "   |   Ukupno kandidata: " + totalAssigned
                + "   |   Održano časova: " + totalCompletedLessons
                + "   |   Prolaznost: " + String.format(Locale.US, "%.1f %%", avgRate);

        return new ReportSnapshot(
                ReportTab.INSTRUCTORS,
                "Izvještaj o radu instruktora",
                "Usporedni pregled broja kandidata, održanih časova i prolaznosti po instruktoru",
                period.getLabel(),
                scopeLabel,
                kpis,
                List.of("Instruktor", "Kandidati", "Održani časovi", "Zakazani časovi", "Rezultati ispita", "Prolaznost"),
                rows,
                footer
        );
    }

    public byte[] buildPdfBytes(ReportSnapshot snapshot, String generatedBy) {
        List<String> lines = new ArrayList<>();
        lines.add("1. METAPODACI IZVJEŠTAJA");
        lines.add("Period: " + snapshot.periodLabel());
        lines.add("Opseg: " + snapshot.scopeLabel());
        lines.add("Izradio: " + (generatedBy != null && !generatedBy.isBlank() ? generatedBy : "Sistem DriveDesk"));
        lines.add("");
        lines.add("2. KLJUČNI POKAZATELJI");
        lines.add("Pokazatelj | Vrijednost | Napomena");
        for (KpiMetric k : snapshot.kpis()) {
            lines.add(k.label() + " | " + k.value() + " | " + (k.note() != null ? k.note() : ""));
        }
        lines.add("");
        lines.add("3. DETALJAN PREGLED PODATAKA");
        lines.add(String.join(" | ", snapshot.headers()));
        if (snapshot.rows().isEmpty()) {
            lines.add("Nema evidentiranih zapisa za odabrane filtere.");
        } else {
            for (ReportTableRow r : snapshot.rows()) {
                lines.add(java.util.stream.Stream.of(r.col1(), r.col2(), r.col3(), r.col4(), r.col5(), r.col6())
                        .map(ReportsService::pdfCell).collect(Collectors.joining(" | ")));
            }
        }
        lines.add("");
        lines.add("------------------------------------------------------------------------");
        lines.add(snapshot.summaryFooter().replace("|", "·"));

        return ReportPdfGenerator.createMultiPagePdf(
                snapshot.title(),
                snapshot.subtitle() + " · " + LocalDate.now().format(DATE_FMT),
                LocalDate.now(),
                lines
        );
    }

    private static String pdfCell(String value) {
        return value == null ? "" : value.replace('|', '¦').replace('\n', ' ').replace('\r', ' ');
    }

    public void exportPdf(ReportSnapshot snapshot, String generatedBy, Path destination) throws IOException {
        byte[] bytes = buildPdfBytes(snapshot, generatedBy);
        if (destination.getParent() != null) {
            Files.createDirectories(destination.getParent());
        }
        Files.write(destination, bytes);
    }

    public void exportCsv(ReportSnapshot snapshot, String generatedBy, Path destination) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append(csv(snapshot.title())).append(';').append(csv(snapshot.periodLabel())).append(';').append(csv(snapshot.scopeLabel())).append('\n');
        sb.append("Izradio;").append(csv(generatedBy)).append(";Datum;").append(csv(LocalDate.now().format(DATE_FMT))).append('\n');
        sb.append('\n');
        sb.append("Pokazatelj;Vrijednost;Napomena\n");
        for (KpiMetric k : snapshot.kpis()) {
            sb.append(csv(k.label())).append(';').append(csv(k.value())).append(';').append(csv(k.note())).append('\n');
        }
        sb.append('\n');
        sb.append(snapshot.headers().stream().map(this::csv).collect(Collectors.joining(";"))).append('\n');
        for (ReportTableRow r : snapshot.rows()) {
            sb.append(List.of(r.col1(), r.col2(), r.col3(), r.col4(), r.col5(), r.col6())
                    .stream().map(this::csv).collect(Collectors.joining(";"))).append('\n');
        }
        sb.append('\n').append(csv(snapshot.summaryFooter())).append('\n');
        if (destination.getParent() != null) {
            Files.createDirectories(destination.getParent());
        }
        Files.writeString(destination, sb.toString(), StandardCharsets.UTF_8);
    }

    public void exportXlsx(ReportSnapshot snapshot, String generatedBy, Path destination) throws IOException {
        OfficeReportExporter.writeXlsx(snapshot, generatedBy, destination);
    }

    public void exportDocx(ReportSnapshot snapshot, String generatedBy, Path destination) throws IOException {
        OfficeReportExporter.writeDocx(snapshot, generatedBy, destination);
    }

    private LocalDate resolveFromDate(ReportPeriod period) {
        LocalDate today = LocalDate.now();
        return switch (period != null ? period : ReportPeriod.ALL) {
            case THIS_MONTH -> today.withDayOfMonth(1);
            case LAST_30_DAYS -> today.minusDays(30);
            case THIS_YEAR -> today.withDayOfYear(1);
            default -> null;
        };
    }

    private Map<Integer, String> buildInstructorNameMap(List<Instructor> instructors) {
        Map<Integer, String> map = new LinkedHashMap<>();
        if (instructors != null) {
            for (Instructor inst : instructors) {
                String name = ((inst.getFirstName() != null ? inst.getFirstName() : "")
                        + " " + (inst.getLastName() != null ? inst.getLastName() : "")).trim();
                map.put(inst.getInstructorId(), name.isEmpty() ? "Instruktor #" + inst.getInstructorId() : name);
            }
        }
        return map;
    }

    private String resolveScopeLabel(Integer instructorIdFilter, Map<Integer, String> instructorNames) {
        if (instructorIdFilter == null) {
            return "Svi instruktori (cijela škola)";
        }
        return instructorNames.getOrDefault(instructorIdFilter, "Instruktor #" + instructorIdFilter);
    }

    private String fullName(Candidate c) {
        return ((c.getFirstName() != null ? c.getFirstName() : "")
                + " " + (c.getLastName() != null ? c.getLastName() : "")).trim();
    }

    public static String formatMoney(BigDecimal amount) {
        BigDecimal val = amount != null ? amount : BigDecimal.ZERO;
        return String.format(Locale.US, "%.2f KM", val.setScale(2, RoundingMode.HALF_UP));
    }

    private String normalize(String query) {
        return query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
    }

    private String csv(String value) {
        String clean = value == null ? "" : value.replace("\"", "\"\"");
        return "\"" + clean + "\"";
    }
}
