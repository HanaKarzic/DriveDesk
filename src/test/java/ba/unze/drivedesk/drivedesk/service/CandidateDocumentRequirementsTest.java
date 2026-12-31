package ba.unze.drivedesk.drivedesk.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CandidateDocumentRequirementsTest {

    @Test
    void excludesParentConsentForEveryCategory() {
        assertFalse(CandidateDocumentRequirements.isRequiredForCandidate(
                "Saglasnost roditelja / staratelja", List.of("B", "D")));
    }

    @Test
    void requiresExistingLicenseCopyOnlyForHeavyVehicleCategories() {
        assertFalse(CandidateDocumentRequirements.isRequiredForCandidate(
                "Kopija postojeće vozačke dozvole", List.of("B")));

        for (String category : List.of("C", "C1", "CE", "D", "D1", "DE")) {
            assertTrue(CandidateDocumentRequirements.isRequiredForCandidate(
                    "Kopija postojeće vozačke dozvole", List.of(category)), category);
        }
    }

    @Test
    void keepsCommonDocumentsRequired() {
        assertTrue(CandidateDocumentRequirements.isRequiredForCandidate(
                "Ljekarsko uvjerenje", List.of("B")));
    }
}