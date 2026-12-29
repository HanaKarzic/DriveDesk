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
import ba.unze.drivedesk.drivedesk.dao.DocumentDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLDocumentDAO;

import ba.unze.drivedesk.drivedesk.model.CandidateCategoryInfo;
import ba.unze.drivedesk.drivedesk.model.TrainingPhaseStatus;

import javafx.scene.control.Alert;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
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
    @FXML private ComboBox<String> categoryFilter;

    @FXML private Label footerLabel;

    @FXML private Button previousPageButton;

    @FXML private Button nextPageButton;

    @FXML private Button pageNumberButton;

    @FXML private ComboBox<String> pageSizeCombo;
    @FXML private InstructorCandidateDialogController candidateDialogController;
    private final CandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();
    private boolean archiveView;
    private final DocumentDAO documentDAO =
            new MySQLDocumentDAO();

    private List<Candidate> myCandidates = List.of();

    private List<Candidate> filteredCandidates = List.of();

    private Map<Integer, List<CandidateCategoryInfo>>
            categoriesByCandidate = Map.of();

    private int pageIndex = 0;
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
        updateStatusOptions();

        pageSizeCombo.setValue("10");

        pageSizeCombo.valueProperty().addListener(
                (observable, oldValue, newValue) -> {

                    pageIndex = 0;

                    renderPage();
                }
        );

        loadCandidates();
    }
    private Instructor requireCurrentInstructor() {

        User user = UserSession.getCurrentUser();

        if (user == null
                || !user.isActive()
                || !"EMPLOYEE".equalsIgnoreCase(user.getRoleName())) {

            throw new IllegalStateException(
                    "Prijavite se kao aktivni instruktor."
            );
        }

        Instructor instructor = instructorDAO
                .findByUserId(user.getUserId())
                .orElseThrow(() -> new IllegalStateException(
                        "Profil prijavljenog instruktora nije pronađen."
                ));

        if (!instructor.isActive()) {

            throw new IllegalStateException(
                    "Instruktorski račun je deaktiviran."
            );
        }

        return instructor;
    }


    @FXML
    private void loadCandidates() {

        try {

            Instructor instructor =
                    requireCurrentInstructor();

            myCandidates = candidateDAO.findByInstructorId(
                    instructor.getInstructorId()
            );

            Set<Integer> candidateIds = myCandidates.stream()
                    .map(Candidate::getCandidateId)
                    .collect(Collectors.toSet());

            categoriesByCandidate =
                    candidateDAO.findAllCandidateCategories()
                            .stream()
                            .filter(info ->
                                    candidateIds.contains(info.candidateId()))
                            .collect(Collectors.groupingBy(
                                    CandidateCategoryInfo::candidateId
                            ));

            String oldCategory = categoryFilter.getValue();

            categoryFilter.getItems().setAll("Sve");

            categoryFilter.getItems().addAll(
                    categoriesByCandidate.values()
                            .stream()
                            .flatMap(List::stream)
                            .map(CandidateCategoryInfo::categoryCode)
                            .distinct()
                            .sorted()
                            .toList()
            );

            categoryFilter.setValue(
                    oldCategory != null
                            && categoryFilter.getItems().contains(oldCategory)
                            ? oldCategory
                            : "Sve"
            );

            applyArchiveFilters();

        } catch (RuntimeException exception) {

            myCandidates = List.of();

            filteredCandidates = List.of();

            categoriesByCandidate = Map.of();

            categoryFilter.getItems().setAll("Sve");
            categoryFilter.setValue("Sve");

            pageIndex = 0;

            renderPage();

            emptyTitleLabel.setText("Greška pri učitavanju");

            emptyDescriptionLabel.setText(
                    "Nije moguće učitati kandidate. "
                            + "Provjerite prijavu i vezu s bazom."
            );

            exception.printStackTrace();
        }
    }


    private void updateStatusOptions() {

        archiveStatusFilter.getItems().setAll(
                "Svi statusi",
                "Završio obuku",
                "Odustao"
        );

        if (!archiveView) {

            archiveStatusFilter.getItems().add(
                    1,
                    "Aktivan"
            );
        }

        archiveStatusFilter.setValue("Svi statusi");
    }


    @FXML
    private void toggleArchiveView() {

        archiveView = !archiveView;

        archiveToggleButton.setText(
                archiveView ? "Svi kandidati" : "Arhiva"
        );

        tableTitleLabel.setText(
                archiveView
                        ? "Arhiva kandidata"
                        : "Lista kandidata"
        );

        tableSubtitleLabel.setText(
                archiveView
                        ? "Arhivirani kandidati instruktora"
                        : "Pregled dodijeljenih kandidata i statusa obuke"
        );

        updateStatusOptions();

        loadCandidates();
    }


    @FXML
    private void applyArchiveFilters() {

        pageIndex = 0;

        String search = candidateSearchField.getText() == null
                ? ""
                : candidateSearchField.getText()
                .trim()
                .toLowerCase(Locale.ROOT);

        String selectedStatus =
                archiveStatusFilter.getValue();

        String selectedCategory =
                categoryFilter.getValue();

        LocalDate selectedDate =
                enrollmentDateFilter.getValue();

        String sort = sortFilter.getValue();

        filteredCandidates = myCandidates.stream()

                // Redovna lista ili arhiva.
                .filter(candidate ->
                        candidate.isArchived() == archiveView)

                // Pretraga po imenu, prezimenu ili JMBG-u.
                .filter(candidate -> {

                    String fullName =
                            (candidate.getFirstName()
                                    + " "
                                    + candidate.getLastName())
                                    .toLowerCase(Locale.ROOT);

                    String reverseName =
                            (candidate.getLastName()
                                    + " "
                                    + candidate.getFirstName())
                                    .toLowerCase(Locale.ROOT);

                    return search.isEmpty()
                            || fullName.contains(search)
                            || reverseName.contains(search)
                            || (candidate.getJmbg() != null
                            && candidate.getJmbg().contains(search));
                })

                // Status obuke.
                .filter(candidate ->
                        matchesTrainingStatus(
                                candidate,
                                selectedStatus
                        ))

                // Kategorija i stvarni datum upisa.
                .filter(candidate ->
                        matchesCategoryAndDate(
                                candidate,
                                selectedCategory,
                                selectedDate
                        ))

                .sorted(archiveComparator(sort))

                .toList();

        renderPage();
    }


    private boolean matchesTrainingStatus(
            Candidate candidate,
            String selectedStatus
    ) {

        if (selectedStatus == null
                || "Svi statusi".equals(selectedStatus)) {

            return true;
        }

        return switch (selectedStatus) {

            case "Aktivan" ->
                    candidate.getTrainingStatus()
                            == TrainingStatus.ACTIVE;

            case "Završio obuku" ->
                    candidate.getTrainingStatus()
                            == TrainingStatus.COMPLETED;

            case "Odustao" ->
                    candidate.getTrainingStatus()
                            == TrainingStatus.DROPPED;

            default -> true;
        };
    }


    private boolean matchesCategoryAndDate(
            Candidate candidate,
            String selectedCategory,
            LocalDate selectedDate
    ) {

        boolean allCategories =
                selectedCategory == null
                        || "Sve".equals(selectedCategory);

        if (allCategories && selectedDate == null) {

            return true;
        }

        return categoriesByCandidate
                .getOrDefault(
                        candidate.getCandidateId(),
                        List.of()
                )
                .stream()

                .anyMatch(info -> {

                    boolean categoryMatches =
                            allCategories
                                    || selectedCategory.equals(info.categoryCode());

                    boolean dateMatches =
                            selectedDate == null
                                    || selectedDate.equals(info.enrollmentDate());

                    return categoryMatches && dateMatches;
                });
    }


    @FXML
    private void clearArchiveFilters() {

        candidateSearchField.clear();

        categoryFilter.setValue("Sve");

        archiveStatusFilter.setValue("Svi statusi");

        enrollmentDateFilter.setValue(null);

        sortFilter.setValue("Najnoviji prvo");

        applyArchiveFilters();
    }


    private Comparator<Candidate> archiveComparator(
            String sort
    ) {

        Comparator<Candidate> byName =
                Comparator.comparing(candidate ->
                        (candidate.getFirstName()
                                + " "
                                + candidate.getLastName())
                                .toLowerCase(Locale.ROOT));

        if ("Ime A–Ž".equals(sort)) {

            return byName;
        }

        if ("Ime Ž–A".equals(sort)) {

            return byName.reversed();
        }

        if ("Najstariji prvo".equals(sort)) {

            return Comparator.comparing(
                    Candidate::getCreatedAt,
                    Comparator.nullsLast(
                            Comparator.naturalOrder()
                    )
            );
        }

        return Comparator.comparing(
                Candidate::getCreatedAt,
                Comparator.nullsLast(
                        Comparator.reverseOrder()
                )
        );
    }


    private void renderPage() {

        int pageSize = pageSizeCombo.getValue() == null
                ? 10
                : Integer.parseInt(pageSizeCombo.getValue());

        int total = filteredCandidates.size();

        int pageCount = Math.max(
                1,
                (int) Math.ceil((double) total / pageSize)
        );

        pageIndex = Math.max(
                0,
                Math.min(pageIndex, pageCount - 1)
        );

        int from = pageIndex * pageSize;

        int to = Math.min(from + pageSize, total);

        tableMetaLabel.setText(
                total + (total == 1 ? " kandidat" : " kandidata")
        );

        pageNumberButton.setText(
                String.valueOf(pageIndex + 1)
        );

        previousPageButton.setDisable(pageIndex == 0);

        nextPageButton.setDisable(
                pageIndex >= pageCount - 1
        );

        footerLabel.setText(
                total == 0
                        ? "Prikazano 0 od 0 kandidata"
                        : "Prikazano " + (from + 1)
                        + "–" + to
                        + " od " + total + " kandidata"
        );

        if (total == 0) {

            emptyTitleLabel.setText(
                    archiveView
                            ? "Nema arhiviranih kandidata za prikaz"
                            : "Nema kandidata za prikaz"
            );

            emptyDescriptionLabel.setText(
                    "Nema kandidata koji odgovaraju odabranim filterima."
            );

            tableBody.getChildren().setAll(emptyState);

            tableBody.setAlignment(Pos.CENTER);

            return;
        }

        List<GridPane> rows = new ArrayList<>();

        for (Candidate candidate
                : filteredCandidates.subList(from, to)) {

            rows.add(createCandidateRow(candidate));
        }

        tableBody.getChildren().setAll(rows);

        tableBody.setAlignment(Pos.TOP_LEFT);
    }


    @FXML
    private void previousPage() {

        if (pageIndex > 0) {

            pageIndex--;

            renderPage();
        }
    }


    @FXML
    private void nextPage() {

        pageIndex++;

        renderPage();
    }
/*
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
*/
private GridPane createCandidateRow(Candidate candidate){        GridPane row = new GridPane();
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
    String categories = categoriesByCandidate
            .getOrDefault(
                    candidate.getCandidateId(),
                    List.of()
            )
            .stream()
            .map(CandidateCategoryInfo::categoryCode)
            .distinct()
            .collect(Collectors.joining(", "));

    row.add(rowValue(categories), 2, 0);

    row.add(
            rowValue(
                    TrainingPhaseStatus.display(
                            candidate.getTheoryStatus()
                    )
            ),
            3,
            0
    );

    row.add(
            rowValue(
                    TrainingPhaseStatus.display(
                            candidate.getDrivingStatus()
                    )
            ),
            4,
            0
    );

    String statusText = switch (candidate.getTrainingStatus()) {

        case ACTIVE -> "Aktivan";

        case COMPLETED -> "Završio obuku";

        case DROPPED -> "Odustao";
    };

    Label status = new Label(statusText);

    status.getStyleClass().addAll(
            "status-badge",

            switch (candidate.getTrainingStatus()) {

                case ACTIVE -> "status-active";

                case COMPLETED -> "status-completed";

                case DROPPED -> "status-dropped";
            }
    );

    row.add(status, 5, 0);

    Button detailsButton = new Button("Detalji");

    detailsButton.getStyleClass().addAll(
            "row-action-button",
            "details-action"
    );

    detailsButton.setOnAction(
            event -> openCandidateDetails(candidate)
    );

    GridPane.setHalignment(
            detailsButton,
            javafx.geometry.HPos.RIGHT
    );

    row.add(detailsButton, 6, 0);

    return row;
    }

    private Label rowValue(String text) {
        Label label = new Label(text == null || text.isBlank() ? "—" : text);
        label.getStyleClass().add("instructor-cell-label");
        label.setMaxWidth(Double.MAX_VALUE);
        return label;
    }

    @FXML
    private void showCandidateDialog() {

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
    private void openCandidateDetails(Candidate selectedCandidate) {

        try {

            Instructor instructor =
                    requireCurrentInstructor();

            Candidate candidate = candidateDAO
                    .findByInstructorId(
                            instructor.getInstructorId()
                    )
                    .stream()
                    .filter(c ->
                            c.getCandidateId()
                                    == selectedCandidate.getCandidateId())
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(
                            "Kandidat više nije dodijeljen ovom instruktoru."
                    ));

            List<CandidateCategoryInfo> categories =
                    candidateDAO.findAllCandidateCategories()
                            .stream()
                            .filter(info ->
                                    info.candidateId()
                                            == candidate.getCandidateId())
                            .toList();

            String documentsStatus =
                    documentDAO
                            .findCandidateDocumentSummaries(
                                    instructor.getInstructorId()
                            )
                            .stream()
                            .filter(summary ->
                                    summary.getCandidateId()
                                            == candidate.getCandidateId())
                            .findFirst()
                            .map(summary ->
                                    summary.isComplete()
                                            ? "Kompletna"
                                            : "Nedostaju dokumenti")
                            .orElse("Nije evidentirano");

            candidateDialogController.prepareDetailsCandidate(
                    candidate,
                    instructor,
                    categories,
                    documentsStatus
            );

            showCandidateDialog();

        } catch (RuntimeException exception) {

            Alert alert = new Alert(Alert.AlertType.ERROR);

            alert.setTitle("Greška");

            alert.setHeaderText(
                    "Detalji kandidata nisu dostupni."
            );

            alert.setContentText(exception.getMessage());

            alert.showAndWait();

            exception.printStackTrace();
        }
    }
}
