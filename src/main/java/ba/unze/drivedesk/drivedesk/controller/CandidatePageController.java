package ba.unze.drivedesk.drivedesk.controller;
import ba.unze.drivedesk.drivedesk.dao.DocumentDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLDocumentDAO;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentSummary;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javafx.geometry.Insets;
import ba.unze.drivedesk.drivedesk.model.CandidateCategoryInfo;

import java.time.LocalDate;
import java.util.Map;
import java.util.HashMap;

import java.util.List;
import ba.unze.drivedesk.drivedesk.dao.CandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.TrainingStatus;


import java.util.Locale;
import java.util.stream.Collectors;
import ba.unze.drivedesk.drivedesk.model.TrainingPhaseStatus;

public class CandidatePageController {
    private final CandidateDAO candidateDAO = new MySQLCandidateDAO();
    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();
    private final DocumentDAO documentDAO = new MySQLDocumentDAO();

    private Map<Integer, CandidateDocumentSummary> candidateDocumentsByCandidate =
            Map.of();
    private List<Candidate> allCandidates = List.of();
    private Map<Integer, List<CandidateCategoryInfo>> candidateCategoriesByCandidate =
            Map.of();

    private final Map<Integer, String> instructorNamesById = new HashMap<>();
    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private ComboBox<String> statusFilter;
    @FXML private ComboBox<String> instructorFilter;
    @FXML private ComboBox<String> documentsFilter;
    @FXML private DatePicker enrollmentDateFilter;
    @FXML private Label candidateTableTitle;
    @FXML private Button applyFiltersButton;
    @FXML private Button clearFiltersButton;
    @FXML private VBox pageContent;
    @FXML private StackPane candidateOverlay;
    @FXML private VBox candidateDrawer;
    @FXML private CandidateDialogController candidateDialogController;
    @FXML private VBox candidatesList;
    @FXML private GridPane candidateTableHeader;
    @FXML private VBox emptyState;
    @FXML private Label pageInfoLabel;
    @FXML private Label totalLabel;
    @FXML private Label drivingLabel;
    @FXML private Label theoryLabel;
    @FXML private Label passedLabel;
    @FXML private Label archivedLabel;
    @FXML private StackPane totalStatCard;
    @FXML private StackPane drivingStatCard;
    @FXML private StackPane theoryStatCard;
    @FXML private StackPane passedStatCard;
    @FXML private StackPane archivedStatCard;

    @FXML
    private void initialize() {
        if (candidateDialogController != null) {
            candidateDialogController.setOnClose(this::closeCandidateDialog);
            candidateDialogController.setOnSave(this::loadCandidates);
        }

        categoryFilter.setValue("Sve");
        statusFilter.getItems().setAll(
                "Svi statusi",
                "Aktivan",
                "U toku",
                "Završen",
                "Odustao",
                "Arhiviran"
        );
        statusFilter.setValue("Svi statusi");

        documentsFilter.setValue("Sve");

        loadInstructorFilter();
        loadCandidates();

        centerTableColumnHeadings();

        addHoverEffect(totalStatCard);
        addHoverEffect(drivingStatCard);
        addHoverEffect(theoryStatCard);
        addHoverEffect(passedStatCard);
        addHoverEffect(archivedStatCard);

        playEntranceAnimation();
    }

    private void centerTableColumnHeadings() {
        if (candidateTableHeader == null) return;
        for (Node node : candidateTableHeader.getChildren()) {
            Integer column = GridPane.getColumnIndex(node);
            if (node instanceof Label label && column != null) {
                label.setMaxWidth(Double.MAX_VALUE);
                GridPane.setHgrow(label, Priority.ALWAYS);
                label.setAlignment(column == 0 ? Pos.CENTER_LEFT : Pos.CENTER);
            }
        }
    }


    private void addCell(GridPane row, Node content, int column, Pos alignment) {
        StackPane cell = new StackPane(content);
        cell.setAlignment(alignment);
        cell.getStyleClass().add("candidate-table-cell");
        GridPane.setColumnIndex(cell, column);
        GridPane.setRowIndex(cell, 0);
        GridPane.setHgrow(cell, Priority.ALWAYS);
        row.getChildren().add(cell);
    }

    private Label badge(String text, String styleClass) {
        Label label = new Label(text);
        label.getStyleClass().add(styleClass);
        return label;
    }

    private void setEmptyState(boolean empty) {
        if (emptyState == null || candidatesList == null) return;
        emptyState.setVisible(empty);
        emptyState.setManaged(empty);
        if (empty) {
            candidatesList.getChildren().setAll(emptyState);
        } else {
            candidatesList.getChildren().remove(emptyState);
        }
    }
/*
    private void updateDemoStatistics(boolean hasCandidate) {
        String value = hasCandidate ? "1" : "0";
        if (totalLabel != null) totalLabel.setText(value);
        if (drivingLabel != null) drivingLabel.setText(value);
        if (theoryLabel != null) theoryLabel.setText(value);
        if (passedLabel != null) passedLabel.setText("0");
        if (archivedLabel != null) archivedLabel.setText("0");
    }
*/
    /*private void showDemoDetails() {
        if (candidateDialogController != null) {
            candidateDialogController.prepareDemoDetails();
        }
        showCandidateDialog();
    }

    private void openEditCandidate() {
        if (candidateDialogController != null) {
            candidateDialogController.prepareDemoEdit();
        }
        showCandidateDialog();
    }
*/
    private void showCandidateDialog() {
        if (candidateOverlay == null || candidateDrawer == null) return;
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
/*
    private void deleteDemoCandidate() {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION,
                "", ButtonType.CANCEL, ButtonType.OK);
        confirmation.setTitle("Potvrda brisanja");
        confirmation.setHeaderText(null);
        confirmation.setGraphic(null);
        confirmation.getDialogPane().getStyleClass().add("candidate-delete-dialog");
        confirmation.getDialogPane().getStylesheets().add(
                getClass().getResource("/ba/unze/drivedesk/drivedesk/css/kandidati.css").toExternalForm());
        ButtonType cancelType = new ButtonType("Odustani", ButtonType.CANCEL.getButtonData());
        ButtonType deleteType = new ButtonType("Da, obriši", ButtonType.OK.getButtonData());
        confirmation.getButtonTypes().setAll(cancelType, deleteType);
        Button cancelButton = (Button) confirmation.getDialogPane().lookupButton(cancelType);
        Button deleteButton = (Button) confirmation.getDialogPane().lookupButton(deleteType);
        cancelButton.getStyleClass().add("delete-dialog-cancel");
        deleteButton.getStyleClass().add("delete-dialog-confirm");
        StackPane deleteIcon = new StackPane();
        deleteIcon.getStyleClass().add("delete-dialog-icon");
        javafx.scene.shape.SVGPath trash = new javafx.scene.shape.SVGPath();
        trash.setContent("M3 6h18M8 6V4h8v2m-9 0 1 14h8l1-14M10 10v6m4-6v6");
        trash.getStyleClass().add("delete-dialog-svg");
        deleteIcon.getChildren().add(trash);
        Label question = new Label("Da li ste sigurni da želite obrisati kandidata?");
        question.getStyleClass().add("delete-dialog-question");
        VBox deleteContent = new VBox(12, deleteIcon, question);
        deleteContent.getStyleClass().add("delete-dialog-content");
        confirmation.getDialogPane().setContent(deleteContent);
        confirmation.getDialogPane().setMinWidth(390);
        confirmation.showAndWait().filter(result -> result.getButtonData() == ButtonType.OK.getButtonData()).ifPresent(result -> {
            setEmptyState(true);
            updateDemoStatistics(false);
            if (pageInfoLabel != null) pageInfoLabel.setText("Prikazano 0 od 0 kandidata");
        });
    }
*/
    @FXML
    private void openCandidateDialog() {
        if (candidateOverlay == null || candidateDrawer == null) {
            return;
        }
        if (candidateDialogController != null) candidateDialogController.prepareNewCandidate();
        showCandidateDialog();
    }

    @FXML
    private void closeCandidateDialog() {
        if (candidateOverlay == null || !candidateOverlay.isVisible()) {
            return;
        }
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

    private void playEntranceAnimation() {
        if (pageContent == null) {
            return;
        }
        List<Node> children = pageContent.getChildren().stream()
                .filter(node -> node != candidateOverlay)
                .toList();
        for (int i = 0; i < children.size(); i++) {
            Node node = children.get(i);
            node.setOpacity(0);
            node.setTranslateY(10);
            FadeTransition fade = new FadeTransition(Duration.millis(280), node);
            fade.setFromValue(0);
            fade.setToValue(1);
            fade.setInterpolator(Interpolator.EASE_OUT);
            TranslateTransition rise = new TranslateTransition(Duration.millis(280), node);
            rise.setFromY(10);
            rise.setToY(0);
            rise.setInterpolator(Interpolator.EASE_OUT);
            ParallelTransition entrance = new ParallelTransition(fade, rise);
            entrance.setDelay(Duration.millis(i * 55L));
            entrance.play();
        }
    }
    private void loadCandidates() {
        try {
            allCandidates = candidateDAO.findAll();

            candidateCategoriesByCandidate =
                    candidateDAO.findAllCandidateCategories()
                            .stream()
                            .collect(Collectors.groupingBy(
                                    CandidateCategoryInfo::candidateId
                            ));

            candidateDocumentsByCandidate =
                    documentDAO.findCandidateDocumentSummaries(null)
                            .stream()
                            .collect(Collectors.toMap(
                                    CandidateDocumentSummary::getCandidateId,
                                    summary -> summary
                            ));

            applyCandidateFilters();

        } catch (Exception exception) {
            showCandidateError(
                    "Nije moguće učitati kandidate iz baze podataka.",
                    exception
            );
        }
    }

    private void loadInstructorFilter() {
        instructorFilter.getItems().clear();
        instructorNamesById.clear();

        instructorFilter.getItems().add("Svi instruktori");

        for (Instructor instructor : instructorDAO.findAll()) {
            String fullName = instructor.getFirstName() + " "
                    + instructor.getLastName();

            instructorNamesById.put(
                    instructor.getInstructorId(),
                    fullName
            );

            instructorFilter.getItems().add(fullName);
        }

        instructorFilter.setValue("Svi instruktori");
    }
    private void addHoverEffect(Node card) {
        if (card == null) {
            return;
        }
        card.setOnMouseEntered(event -> {
            if (!card.getStyleClass().contains("stat-card-hover")) {
                card.getStyleClass().add("stat-card-hover");
            }
            TranslateTransition lift = new TranslateTransition(Duration.millis(150), card);
            lift.setToY(-3);
            lift.setInterpolator(Interpolator.EASE_OUT);
            lift.play();
        });
        card.setOnMouseExited(event -> {
            card.getStyleClass().remove("stat-card-hover");
            TranslateTransition settle = new TranslateTransition(Duration.millis(150), card);
            settle.setToY(0);
            settle.setInterpolator(Interpolator.EASE_OUT);
            settle.play();
        });
    }
    @FXML
    private void applyFilters() {
        applyCandidateFilters();
    }

    @FXML
    private void clearFilters() {
        searchField.clear();
        categoryFilter.setValue("Sve");
        statusFilter.setValue("Svi statusi");
        instructorFilter.setValue("Svi instruktori");
        documentsFilter.setValue("Sve");
        enrollmentDateFilter.setValue(null);

        applyCandidateFilters();
    }

    // Otvaranje kandidata iz globalne dashboard pretrage.
    void showDashboardCandidate(String jmbg, boolean archived) {
        searchField.setText(jmbg);
        statusFilter.setValue(archived ? "Arhiviran" : "Svi statusi");
        applyCandidateFilters();
    }

    private void applyCandidateFilters() {
        String search = searchField.getText() == null
                ? ""
                : searchField.getText().trim().toLowerCase(Locale.ROOT);

        String selectedStatus = statusFilter.getValue();
        String selectedInstructor = instructorFilter.getValue();
        String selectedCategory = categoryFilter.getValue();
        String selectedDocuments = documentsFilter.getValue();
        LocalDate selectedEnrollmentDate = enrollmentDateFilter.getValue();

        List<Candidate> filtered = allCandidates.stream()

                .filter(candidate -> {
                    String fullName = (
                            candidate.getFirstName() + " " + candidate.getLastName()
                    ).toLowerCase(Locale.ROOT);

                    String reverseName = (
                            candidate.getLastName() + " " + candidate.getFirstName()
                    ).toLowerCase(Locale.ROOT);

                    String jmbg = candidate.getJmbg() == null
                            ? ""
                            : candidate.getJmbg();

                    return search.isEmpty()
                            || fullName.contains(search)
                            || reverseName.contains(search)
                            || jmbg.contains(search);
                })

                .filter(candidate -> {

                    // Poseban prikaz arhiviranih kandidata.
                    if ("Arhiviran".equals(selectedStatus)) {

                        return candidate.isArchived();
                    }

                    // Arhivirani kandidati ne pripadaju redovnoj listi.
                    if (candidate.isArchived()) {

                        return false;
                    }

                    if (selectedStatus == null
                            || "Svi statusi".equals(selectedStatus)) {

                        return true;
                    }

                    return switch (selectedStatus) {

                        case "Aktivan", "U toku" ->
                                candidate.getTrainingStatus()
                                        == TrainingStatus.ACTIVE;

                        case "Završen" ->
                                candidate.getTrainingStatus()
                                        == TrainingStatus.COMPLETED;

                        case "Odustao" ->
                                candidate.getTrainingStatus()
                                        == TrainingStatus.DROPPED;

                        default -> true;
                    };
                })

                .filter(candidate -> {
                    if (selectedInstructor == null
                            || selectedInstructor.equals("Svi instruktori")) {
                        return true;
                    }

                    return selectedInstructor.equals(
                            instructorNamesById.get(candidate.getInstructorId())
                    );
                })

                .filter(candidate -> {
                    if ((selectedCategory == null || selectedCategory.equals("Sve"))
                            && selectedEnrollmentDate == null) {
                        return true;
                    }

                    return candidateCategoriesByCandidate
                            .getOrDefault(candidate.getCandidateId(), List.of())
                            .stream()
                            .anyMatch(category -> {
                                boolean categoryMatches =
                                        selectedCategory == null
                                                || selectedCategory.equals("Sve")
                                                || selectedCategory.equals(category.categoryCode());

                                boolean dateMatches =
                                        selectedEnrollmentDate == null
                                                || selectedEnrollmentDate.equals(category.enrollmentDate());

                                return categoryMatches && dateMatches;
                            });
                })
                .filter(candidate -> {
                    if (selectedDocuments == null
                            || selectedDocuments.equals("Sve")) {
                        return true;
                    }

                    CandidateDocumentSummary summary =
                            candidateDocumentsByCandidate.get(candidate.getCandidateId());

                    boolean complete = summary != null && summary.isComplete();

                    return switch (selectedDocuments) {
                        case "Kompletna" -> complete;
                        case "Nedostaje" -> !complete;
                        default -> true;
                    };
                })
                .collect(Collectors.toList());
        candidateTableTitle.setText(
                "Arhiviran".equals(selectedStatus)
                        ? "Arhivirani kandidati"
                        : "Lista kandidata"
        );
        displayCandidates(filtered);
    }
    private void displayCandidates(List<Candidate> candidates) {
        candidatesList.getChildren().clear();

        if (candidates.isEmpty()) {
            setEmptyState(true);
        } else {
            setEmptyState(false);

            for (Candidate candidate : candidates) {
                candidatesList.getChildren().add(
                        createCandidateRow(candidate)
                );
            }
        }

        totalLabel.setText(
                String.valueOf(allCandidates.size())
        );

        long activeDriving = allCandidates.stream()
                .filter(c -> !c.isArchived())
                .filter(c -> c.getTrainingStatus() == TrainingStatus.ACTIVE)
                .filter(c -> c.getDrivingStatus()
                        == TrainingPhaseStatus.IN_PROGRESS)
                .count();

        long activeTheory = allCandidates.stream()
                .filter(c -> !c.isArchived())
                .filter(c -> c.getTrainingStatus() == TrainingStatus.ACTIVE)
                .filter(c -> c.getTheoryStatus()
                        == TrainingPhaseStatus.IN_PROGRESS)
                .count();

        long completed = allCandidates.stream()
                .filter(c -> c.getTrainingStatus()
                        == TrainingStatus.COMPLETED)
                .count();

        long archived = allCandidates.stream()
                .filter(Candidate::isArchived)
                .count();

        drivingLabel.setText(String.valueOf(activeDriving));
        theoryLabel.setText(String.valueOf(activeTheory));
        passedLabel.setText(String.valueOf(completed));
        archivedLabel.setText(String.valueOf(archived));

        long groupTotal =
                "Arhiviran".equals(statusFilter.getValue())
                        ? archived
                        : allCandidates.size() - archived;

        pageInfoLabel.setText(
                "Prikazano " + candidates.size()
                        + " od " + groupTotal + " kandidata"
        );
    }
    private GridPane createCandidateRow(Candidate candidate) {
        GridPane row = new GridPane();

        row.getStyleClass().add("candidate-table-row");

        double[] widths = {17, 13, 8, 12, 7, 7, 10, 11, 15};

        for (int i = 0; i < widths.length; i++) {
            javafx.scene.layout.ColumnConstraints column =
                    new javafx.scene.layout.ColumnConstraints();

            column.setPercentWidth(widths[i]);
            row.getColumnConstraints().add(column);
        }

        Label name = new Label(
                candidate.getFirstName() + " " + candidate.getLastName()
        );
        name.getStyleClass().add("candidate-primary-name");

        String contractNumber =
                candidate.getContractNumber();

        Label jmbg = new Label(
                candidate.getJmbg()
                        + (contractNumber == null || contractNumber.isBlank()
                        ? ""
                        : "\n" + contractNumber)
        );        jmbg.getStyleClass().add("candidate-secondary-name");

        String categoryCodes = candidateCategoriesByCandidate
                .getOrDefault(candidate.getCandidateId(), List.of())
                .stream()
                .map(CandidateCategoryInfo::categoryCode)
                .distinct()
                .collect(Collectors.joining(", "));

        Label category = new Label(
                categoryCodes.isEmpty() ? "—" : categoryCodes
        );
        category.getStyleClass().add("category-badge");

        String instructorName = instructorNamesById.getOrDefault(
                candidate.getInstructorId(),
                "Nepoznat instruktor"
        );

        Label instructor = new Label(instructorName);

        Label theory = new Label(
                candidate.getTheoryStatus() == null
                        ? "—"
                        : TrainingPhaseStatus.display(
                        candidate.getTheoryStatus()
                )
        );

        Label driving = new Label(
                candidate.getDrivingStatus() == null
                        ? "—"
                        : TrainingPhaseStatus.display(
                        candidate.getDrivingStatus()
                )
        );

        CandidateDocumentSummary summary =
                candidateDocumentsByCandidate.get(
                        candidate.getCandidateId()
                );

        Label documents = new Label(
                summary == null
                        ? "—"
                        : summary.isComplete()
                        ? "Kompletna"
                        : "Nedostaje"
        );

        Label status = new Label(
                switch (candidate.getTrainingStatus()) {
                    case ACTIVE -> "Aktivan";
                    case COMPLETED -> "Završen";
                    case DROPPED -> "Odustao";
                }
        );
        status.getStyleClass().add("status-badge");
        if (candidate.isArchived()) {
            status.setText("Arhiviran");
        }
        Button detailsButton = new Button("Detalji");

        Button editButton = new Button("Uredi");

        Button archiveButton = new Button(
                candidate.isArchived()
                        ? "Vrati"
                        : "Arhiviraj"
        );

        detailsButton.setOnAction(
                e -> openCandidateDetails(candidate)
        );

        editButton.setOnAction(
                e -> openCandidateEdit(candidate)
        );

        editButton.setDisable(candidate.isArchived());

        archiveButton.setOnAction(
                e -> toggleCandidateArchive(candidate)
        );

        HBox actions = new HBox(
                5,
                detailsButton,
                editButton,
                archiveButton
        );
        row.add(name, 0, 0);
        row.add(jmbg, 1, 0);
        row.add(category, 2, 0);
        row.add(instructor, 3, 0);
        row.add(theory, 4, 0);
        row.add(driving, 5, 0);
        row.add(documents, 6, 0);
        row.add(status, 7, 0);
        row.add(actions, 8, 0);

        return row;
    }
    private void openCandidateDetails(Candidate candidate) {

        if (candidateDialogController == null) {
            return;
        }

        try {

            candidateDialogController
                    .prepareDetailsCandidate(candidate);

            showCandidateDialog();

        } catch (Exception exception) {

            showCandidateError(
                    "Greška prilikom učitavanja detalja kandidata.",
                    exception
            );
        }
    }
    private void openCandidateEdit(Candidate candidate) {

        if (candidateDialogController == null
                || candidate.isArchived()) {

            return;
        }

        try {

            candidateDialogController
                    .prepareEditCandidate(candidate);

            showCandidateDialog();

        } catch (Exception exception) {

            showCandidateError(
                    "Greška prilikom učitavanja kandidata.",
                    exception
            );
        }
    }
    private void toggleCandidateArchive(Candidate candidate) {

        boolean newArchivedStatus =
                !candidate.isArchived();

        if (newArchivedStatus
                && candidate.getTrainingStatus()
                == TrainingStatus.ACTIVE) {

            Alert warning =
                    new Alert(Alert.AlertType.WARNING);

            warning.setTitle("Arhiviranje kandidata");

            warning.setHeaderText(
                    "Kandidat je još uvijek aktivan."
            );

            warning.setContentText(
                    "Prije arhiviranja promijenite status obuke "
                            + "u Završen ili Odustao."
            );

            warning.showAndWait();

            return;
        }

        Alert confirmation =
                new Alert(Alert.AlertType.CONFIRMATION);

        confirmation.setTitle(
                newArchivedStatus
                        ? "Arhiviranje kandidata"
                        : "Vraćanje kandidata iz arhive"
        );

        confirmation.setHeaderText("Da li ste sigurni?");

        String fullName =
                candidate.getFirstName()
                        + " "
                        + candidate.getLastName();

        confirmation.setContentText(
                newArchivedStatus
                        ? "Želite li arhivirati kandidata "
                        + fullName
                        + "?\n\nSvi prethodni podaci "
                        + "i evidencije ostaju sačuvani."
                        : "Želite li vratiti kandidata "
                        + fullName
                        + " iz arhive?"
        );

        if (confirmation.showAndWait()
                .orElse(ButtonType.CANCEL)
                != ButtonType.OK) {

            return;
        }

        try {

            boolean updated = candidateDAO.setArchived(
                    candidate.getCandidateId(),
                    newArchivedStatus
            );

            if (!updated) {

                showCandidateError(
                        "Status kandidata nije moguće promijeniti.",
                        null
                );

                return;
            }

            loadCandidates();

            Alert success =
                    new Alert(Alert.AlertType.INFORMATION);

            success.setTitle("Uspješno");
            success.setHeaderText(null);

            success.setContentText(
                    newArchivedStatus
                            ? "Kandidat je uspješno arhiviran."
                            : "Kandidat je uspješno vraćen iz arhive."
            );

            success.showAndWait();

        } catch (Exception exception) {

            showCandidateError(
                    "Greška prilikom promjene arhiviranosti.",
                    exception
            );
        }
    }

    private void showCandidateError(String message, Exception exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Greška");
        alert.setHeaderText(message);
        alert.setContentText(
                exception == null ? "" : exception.getMessage()
        );
        alert.showAndWait();
    }
}
