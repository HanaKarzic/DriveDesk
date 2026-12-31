package ba.unze.drivedesk.drivedesk.service;

import java.util.Collection;
import java.util.Locale;

public final class CandidateDocumentRequirements {

    private CandidateDocumentRequirements() {
    }

    public static boolean isRequiredForCandidate(String documentName, Collection<String> categoryCodes) {
        String normalizedName = normalize(documentName);
        if (normalizedName.contains("saglasnost roditelja")) {
            return false;
        }
        if (normalizedName.contains("kopija") && normalizedName.contains("vozačke dozvole")) {
            return requiresExistingLicense(categoryCodes);
        }
        return true;
    }

    private static boolean requiresExistingLicense(Collection<String> categoryCodes) {
        if (categoryCodes == null) {
            return false;
        }
        return categoryCodes.stream()
                .map(code -> normalize(code).replaceAll("\\s+", "").toUpperCase(Locale.ROOT))
                .anyMatch(code -> code.equals("C") || code.startsWith("C1") || code.equals("CE")
                        || code.equals("D") || code.startsWith("D1") || code.equals("DE"));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}