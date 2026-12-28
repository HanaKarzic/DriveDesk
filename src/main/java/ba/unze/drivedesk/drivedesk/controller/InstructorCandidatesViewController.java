package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.dao.CandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.TrainingStatus;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.time.LocalDate;

public class InstructorCandidatesViewController {
    @FXML private StackPane pageRoot;
    @FXML private StackPane candidateOverlay;
    @FXML private VBox candidateDrawer;
    @FXML private StackPane candidateHero;
    @FXML private StackPane candidatesKpiCard;
    @FXML private StackPane drivingKpiCard;
    @FXML private StackPane theoryKpiCard;
    @FXML private StackPane examsKpiCard;
    @FXML private Button archiveToggleButton;
    @FXML private Label tableTitleLabel;
    @FXML private Label tableSubtitleLabel;
    @FXML private Label tableMetaLabel;
    @FXML private Label emptyTitleLabel;
    @FXML private Label emptyDescriptionLabel;
    @FXML private VBox tableBody;
    @FXML private VBox emptyState;
    @FXML private TextField candidateSearchField;
    @FXML private ComboBox<String> archiveStatusFilter;
    @FXML private DatePicker enrollmentDateFilter;
    @FXML private ComboBox<String> sortFilter;
    @FXML private InstructorCandidateDialogController candidateDialogController;
    private final CandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();
    private boolean archiveView;
    private List<Candidate> archivedCandidates = List.of();

    @FXML
    private void initialize() {
        pageRoot.getStylesheets().add(getClass().getResource(
                "/ba/unze/drivedesk/drivedesk/css/kandidati.css").toExternalForm());
        // Ponovo primijeni stil ove stranice nakon zajedničkog admin CSS-a,
        // koji inače ograničava filter na bočnu kolonu širine 230 px.
        pageRoot.getStylesheets().add(getClass().getResource(
                "/ba/unze/drivedesk/drivedesk/instruktor/css/moji-kandidati.css").toExternalForm());

        DashboardController.addHeaderDecoration(candidateHero);
        candidateOverlay.setVisible(false);
        candidateOverlay.setManaged(false);
        candidateDialogController.setOnClose(this::closeCandidateDialog);
        CardHoverEffects.attach(candidatesKpiCard);
        CardHoverEffects.attach(drivingKpiCard);
        CardHoverEffects.attach(theoryKpiCard);
        CardHoverEffects.attach(examsKpiCard);
        if (!candidateDrawer.getChildren().isEmpty()) {
            VBox.setVgrow(candidateDrawer.getChildren().get(0), Priority.ALWAYS);
        }

    }

    @FXML
    private void toggleArchiveView() {
        archiveView = !archiveView;
        archiveToggleButton.setText(archiveView ? "Svi kandidati" : "Arhiva");
        if (archiveView) {
            tableTitleLabel.setText("Arhiva kandidata");
            tableSubtitleLabel.setText("Završeni kandidati i kandidati koji su odustali");
            tableMetaLabel.setText("Arhiva");
            emptyTitleLabel.setText("Arhiva je prazna");
            emptyDescriptionLabel.setText("Završeni ili odustali kandidati pojavit će se ovdje.");
            loadArchiveCandidates();
        } else {
            tableTitleLabel.setText("Lista kandidata");
            tableSubtitleLabel.setText("Pregled dodijeljenih kandidata i statusa obuke");
            tableMetaLabel.setText("0 kandidata");
            emptyTitleLabel.setText("Još nema kandidata");
            emptyDescriptionLabel.setText("Kandidati koje pratite pojavit će se ovdje.");
            tableBody.getChildren().setAll(emptyState);
        }
    }

    private void loadArchiveCandidates() {
        try {
            User user = UserSession.getCurrentUser();
            if (user == null) {
                showEmptyArchive("Prijavite se ponovo da biste vidjeli arhivu.");
                return;
            }
            Optional<Instructor> instructor = instructorDAO.findByUserId(user.getUserId());
            if (instructor.isEmpty()) {
                showEmptyArchive("Nije pronađen profil trenutno prijavljenog instruktora.");
                return;
            }

            archivedCandidates = candidateDAO.findByInstructorId(instructor.get().getInstructorId())
                    .stream()
                    .filter(candidate -> candidate.getTrainingStatus() == TrainingStatus.COMPLETED
                            || candidate.getTrainingStatus() == TrainingStatus.DROPPED)
                    .toList();
            renderArchiveCandidates();
        } catch (RuntimeException exception) {
            showEmptyArchive("Arhiva kandidata trenutno nije dostupna.");
        }
    }

    @FXML
    private void applyArchiveFilters() {
        if (archiveView) renderArchiveCandidates();
    }

    @FXML
    private void clearArchiveFilters() {
        candidateSearchField.clear();
        archiveStatusFilter.setValue("Svi statusi");
        enrollmentDateFilter.setValue(null);
        sortFilter.setValue("Najnoviji prvo");
        if (archiveView) renderArchiveCandidates();
    }

    private void renderArchiveCandidates() {
        String search = candidateSearchField.getText() == null
                ? "" : candidateSearchField.getText().trim().toLowerCase(Locale.ROOT);
        String selectedStatus = archiveStatusFilter.getValue();
        LocalDate selectedDate = enrollmentDateFilter.getValue();
        String sort = sortFilter.getValue();

        List<Candidate> visible = archivedCandidates.stream()
                .filter(candidate -> search.isEmpty()
                        || (candidate.getFirstName() + " " + candidate.getLastName()).toLowerCase(Locale.ROOT).contains(search)
                        || (candidate.getJmbg() != null && candidate.getJmbg().contains(search)))
                .filter(candidate -> selectedStatus == null || selectedStatus.equals("Svi statusi")
                        || (selectedStatus.equals("Završio obuku") && candidate.getTrainingStatus() == TrainingStatus.COMPLETED)
                        || (selectedStatus.equals("Odustao") && candidate.getTrainingStatus() == TrainingStatus.DROPPED))
                .filter(candidate -> selectedDate == null || (candidate.getCreatedAt() != null
                        && candidate.getCreatedAt().toLocalDate().equals(selectedDate)))
                .sorted(archiveComparator(sort))
                .toList();

        tableMetaLabel.setText(visible.size() + (visible.size() == 1 ? " kandidat" : " kandidata"));
        if (visible.isEmpty()) {
            showEmptyArchive(archivedCandidates.isEmpty()
                    ? "Završeni ili odustali kandidati pojavit će se ovdje."
                    : "Nema kandidata koji odgovaraju odabranim filterima.");
            return;
        }

        List<GridPane> rows = new ArrayList<>();
        for (Candidate candidate : visible) rows.add(createArchiveRow(candidate));
        tableBody.getChildren().setAll(rows);
        tableBody.setAlignment(Pos.TOP_LEFT);
    }

    private Comparator<Candidate> archiveComparator(String sort) {
        Comparator<Candidate> byName = Comparator.comparing(candidate ->
                (candidate.getFirstName() + " " + candidate.getLastName()).toLowerCase(Locale.ROOT));
        Comparator<Candidate> byDate = Comparator.comparing(Candidate::getCreatedAt,
                Comparator.nullsLast(Comparator.naturalOrder()));
        if ("Najstariji prvo".equals(sort)) return byDate;
        if ("Ime A–Ž".equals(sort)) return byName;
        if ("Ime Ž–A".equals(sort)) return byName.reversed();
        return byDate.reversed();
    }

    private void showEmptyArchive(String message) {
        tableMetaLabel.setText("0 kandidata");
        emptyDescriptionLabel.setText(message);
        tableBody.getChildren().setAll(emptyState);
    }

    private GridPane createArchiveRow(Candidate candidate) {
        GridPane row = new GridPane();
        row.getStyleClass().add("candidate-table-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setHgap(10);
        row.setPadding(new Insets(9, 14, 9, 14));
        row.setMaxWidth(Double.MAX_VALUE);
        double[] widths = {21, 15, 10, 13, 13, 17, 11};
        for (double width : widths) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(width);
            column.setHgrow(Priority.ALWAYS);
            row.getColumnConstraints().add(column);
        }

        VBox nameCell = new VBox(2);
        nameCell.getStyleClass().add("candidate-name-cell");
        Label name = new Label((candidate.getFirstName() + " " + candidate.getLastName()).trim());
        name.getStyleClass().add("candidate-primary-name");
        Label note = new Label("Kandidat");
        note.getStyleClass().add("candidate-secondary-name");
        nameCell.getChildren().addAll(name, note);
        row.add(nameCell, 0, 0);
        row.add(rowValue(candidate.getJmbg()), 1, 0);
        row.add(rowValue("—"), 2, 0);
        row.add(rowValue("—"), 3, 0);
        row.add(rowValue("—"), 4, 0);

        Label status = new Label(candidate.getTrainingStatus() == TrainingStatus.COMPLETED
                ? "Završio obuku" : "Odustao");
        status.getStyleClass().addAll("status-badge", candidate.getTrainingStatus() == TrainingStatus.COMPLETED
                ? "status-completed" : "status-dropped");
        row.add(status, 5, 0);
        Label noAction = rowValue("—");
        noAction.setAlignment(Pos.CENTER_RIGHT);
        row.add(noAction, 6, 0);
        return row;
    }

    private Label rowValue(String text) {
        Label label = new Label(text == null || text.isBlank() ? "—" : text);
        label.getStyleClass().add("instructor-cell-label");
        label.setMaxWidth(Double.MAX_VALUE);
        return label;
    }

    @FXML
    private void openCandidateDialog() {
        candidateDialogController.prepareNewCandidate();
        candidateOverlay.setManaged(true);
        candidateOverlay.setVisible(true);
        candidateOverlay.setOpacity(0);
        candidateDrawer.setTranslateX(36);

        FadeTransition fade = new FadeTransition(Duration.millis(190), candidateOverlay);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setInterpolator(Interpolator.EASE_OUT);
        TranslateTransition slide = new TranslateTransition(Duration.millis(260), candidateDrawer);
        slide.setFromX(36);
        slide.setToX(0);
        slide.setInterpolator(Interpolator.SPLINE(0.16, 1.0, 0.30, 1.0));
        new ParallelTransition(fade, slide).play();
    }

    @FXML
    private void closeCandidateDialog() {
        if (!candidateOverlay.isVisible()) return;
        FadeTransition fade = new FadeTransition(Duration.millis(150), candidateOverlay);
        fade.setFromValue(candidateOverlay.getOpacity());
        fade.setToValue(0);
        TranslateTransition slide = new TranslateTransition(Duration.millis(170), candidateDrawer);
        slide.setToX(36);
        slide.setInterpolator(Interpolator.EASE_IN);
        ParallelTransition close = new ParallelTransition(fade, slide);
        close.setOnFinished(event -> {
            candidateOverlay.setVisible(false);
            candidateOverlay.setManaged(false);
            candidateDrawer.setTranslateX(0);
        });
        close.play();
    }
}
