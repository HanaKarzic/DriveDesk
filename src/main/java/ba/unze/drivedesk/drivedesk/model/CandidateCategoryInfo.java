package ba.unze.drivedesk.drivedesk.model;

import java.time.LocalDate;

public record CandidateCategoryInfo(
        int candidateId,
        int categoryId,
        String categoryCode,
        LocalDate enrollmentDate,
        TrainingStatus status
) {
}