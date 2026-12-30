
package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.CandidateCategoryInfo;
import ba.unze.drivedesk.drivedesk.model.TrainingStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CandidateDAO {

    int insert(Candidate candidate);

    Optional<Candidate> findById(int candidateId);

    Optional<Candidate> findByJmbg(String jmbg);

    List<Candidate> findAll();
    List<CandidateCategoryInfo> findAllCandidateCategories();

    default List<Candidate> findByInstructorId(int instructorId) {
        return findAll().stream()
                .filter(c -> c.getInstructorId() == instructorId)
                .toList();
    }

    default List<String> findCategoryCodesByCandidateId(int candidateId) {
        return List.of();
    }

    default void saveCandidateCategory(int candidateId, int categoryId, LocalDate enrollmentDate, TrainingStatus status) {
    }
    boolean update(Candidate candidate);

    boolean deleteById(int candidateId);
    boolean setArchived(int candidateId, boolean archived);

    int saveWithCategory(
            Candidate candidate,
            Integer originalCategoryId,
            int categoryId,
            LocalDate enrollmentDate,
            TrainingStatus categoryStatus
    );
}
