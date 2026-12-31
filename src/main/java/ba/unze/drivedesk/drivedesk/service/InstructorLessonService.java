package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.dao.CandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.ExamDAO;
import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.LessonDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLExamDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLLessonDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLVehicleDAO;
import ba.unze.drivedesk.drivedesk.dao.VehicleDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.CandidateCategoryInfo;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Lesson;
import ba.unze.drivedesk.drivedesk.model.LessonStatus;
import ba.unze.drivedesk.drivedesk.model.TrainingStatus;
import ba.unze.drivedesk.drivedesk.model.User;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Dohvat i evidentiranje casova u kontekstu prijavljenog instruktora. */
public class InstructorLessonService {
    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();
    private final CandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final LessonDAO lessonDAO = new MySQLLessonDAO();
    private final ExamDAO examDAO = new MySQLExamDAO();
    private final VehicleDAO vehicleDAO = new MySQLVehicleDAO();

    public record LessonEntry(Lesson lesson, String candidateName,
                              String jmbg, String categoryCode, String vehicleName) {}

    public record Overview(List<LessonEntry> lessons, List<Candidate> activeCandidates) {}

    private int currentInstructorId() {
        User user = UserSession.getCurrentUser();
        if (user == null || !user.isActive() || !"EMPLOYEE".equals(user.getRoleName())) {
            throw new IllegalStateException("Potrebna je prijava instruktora.");
        }
        return instructorDAO.findByUserId(user.getUserId())
                .filter(Instructor::isActive)
                .orElseThrow(() -> new IllegalStateException("Instruktorski račun nije aktivan."))
                .getInstructorId();
    }

    public static String fullName(Candidate candidate) {
        return candidate.getFirstName() + " " + candidate.getLastName();
    }

    private static boolean activeCandidate(Candidate candidate) {
        return !candidate.isArchived() && candidate.getTrainingStatus() == TrainingStatus.ACTIVE;
    }

    private List<Candidate> activeCandidates(int instructorId) {
        return candidateDAO.findByInstructorId(instructorId).stream()
                .filter(InstructorLessonService::activeCandidate)
                .sorted(Comparator.comparing(InstructorLessonService::fullName))
                .toList();
    }

    public List<Candidate> activeCandidates() {
        return activeCandidates(currentInstructorId());
    }

    public List<CandidateCategoryInfo> categoriesFor(int candidateId) {
        int instructorId = currentInstructorId();
        Candidate candidate = candidateDAO.findById(candidateId)
                .filter(c -> c.getInstructorId() == instructorId && activeCandidate(c))
                .orElseThrow(() -> new IllegalArgumentException("Kandidat nije aktivan kod ovog instruktora."));
        return activeCategories(candidate.getCandidateId());
    }

    private List<CandidateCategoryInfo> activeCategories(int candidateId) {
        return candidateDAO.findAllCandidateCategories().stream()
                .filter(c -> c.candidateId() == candidateId && c.status() == TrainingStatus.ACTIVE)
                .sorted(Comparator.comparing(CandidateCategoryInfo::categoryCode))
                .toList();
    }

    public Overview loadOverview() {
        int instructorId = currentInstructorId();
        Map<Integer, Optional<Candidate>> candidates = new HashMap<>();
        Map<Integer, String> categories = new HashMap<>();
        examDAO.findAllCategories().forEach(c -> categories.put(c.categoryId(), c.categoryCode()));
        String assignedVehicle = vehicleDAO.findByInstructorId(instructorId).stream().findFirst()
                .map(vehicle -> vehicle.getDisplayName() + " • " + vehicle.getPlate())
                .orElse("—");

        // Cas je istorijski vezan za instruktora koji ga je evidentirao.
        // Ne odbacujemo stare casove arhiviranog ili prerasporedjenog kandidata.
        List<LessonEntry> entries = lessonDAO.findByInstructorId(instructorId).stream()
                .map(lesson -> {
                    Optional<Candidate> candidate = candidates.computeIfAbsent(
                            lesson.getCandidateId(), candidateDAO::findById);
                    String vehicle = lesson.getVehicle() == null || lesson.getVehicle().isBlank()
                            ? assignedVehicle : lesson.getVehicle().trim();
                    return new LessonEntry(lesson,
                            candidate.map(InstructorLessonService::fullName).orElse("Nepoznat kandidat"),
                            candidate.map(Candidate::getJmbg).orElse(""),
                            categories.getOrDefault(lesson.getCategoryId(), "—"), vehicle);
                })
                .toList();

        return new Overview(entries, activeCandidates(instructorId));
    }

    public int save(Lesson lesson) {
        int instructorId = currentInstructorId();
        if (lesson == null || lesson.getLessonDate() == null || lesson.getLessonType() == null
                || lesson.getDurationMinutes() == null || lesson.getDurationMinutes() <= 0) {
            throw new IllegalArgumentException("Unesite sve obavezne podatke o času.");
        }

        if (lesson.getLessonStatus() != LessonStatus.SCHEDULED
                && lesson.getLessonStatus() != LessonStatus.COMPLETED) {
            throw new IllegalArgumentException("Odaberite zakazan ili održan čas.");
        }
        LocalDateTime now = LocalDateTime.now();
        if (lesson.getLessonStatus() == LessonStatus.SCHEDULED
                && lesson.getLessonDate().isBefore(now)) {
            throw new IllegalArgumentException("Zakazani čas mora biti u budućnosti.");
        }
        if (lesson.getLessonStatus() == LessonStatus.COMPLETED
                && lesson.getLessonDate().plusMinutes(lesson.getDurationMinutes()).isAfter(now)) {
            throw new IllegalArgumentException("Održani čas mora biti završen.");
        }

        // Ponovna provjera prava neposredno prije upisa; ID instruktora se ne preuzima iz forme.
        candidateDAO.findById(lesson.getCandidateId())
                .filter(c -> c.getInstructorId() == instructorId && activeCandidate(c))
                .orElseThrow(() -> new IllegalArgumentException("Kandidat više nije aktivan kod vas."));

        boolean eligible = activeCategories(lesson.getCandidateId()).stream()
                .anyMatch(c -> c.categoryId() == lesson.getCategoryId()
                        && !lesson.getLessonDate().toLocalDate().isBefore(c.enrollmentDate()));
        if (!eligible) {
            throw new IllegalArgumentException("Kategorija nije aktivna ili čas prethodi upisu.");
        }

        lesson.setInstructorId(instructorId);
        return lessonDAO.insert(lesson);
    }
}
