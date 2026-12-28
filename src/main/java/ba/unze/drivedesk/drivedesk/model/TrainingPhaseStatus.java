package ba.unze.drivedesk.drivedesk.model;

public enum TrainingPhaseStatus {

    NOT_STARTED("Nije počela"),
    IN_PROGRESS("U toku"),
    COMPLETED("Završena");

    private final String displayName;

    TrainingPhaseStatus(String displayName) {
        this.displayName = displayName;
    }

    public static String display(TrainingPhaseStatus status) {
        return status == null
                ? "Nije evidentirano"
                : status.displayName;
    }

    public static TrainingPhaseStatus fromDisplay(String value) {

        for (TrainingPhaseStatus status : values()) {

            if (status.displayName.equals(value)) {
                return status;
            }
        }

        return null;
    }
}