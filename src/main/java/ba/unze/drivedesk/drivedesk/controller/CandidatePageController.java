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

            if (instructor.isActive()) {
                instructorFilter.getItems().add(fullName);
            }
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

                // Pretraga po imenu, prezimenu i JMBG-u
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
                    if (selectedStatus == null
                            || selectedStatus.equals("Svi statusi")) {
                        return true;
                    }

                    return switch (selectedStatus) {
                        case "Aktivan", "U toku" ->
                                candidate.getTrainingStatus() == TrainingStatus.ACTIVE;

                        case "Arhiviran" ->
                                candidate.getTrainingStatus() == TrainingStatus.COMPLETED
                                        || candidate.getTrainingStatus() == TrainingStatus.DROPPED;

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

        totalLabel.setText(String.valueOf(allCandidates.size()));

        long active = allCandidates.stream()
                .filter(c -> c.getTrainingStatus() == TrainingStatus.ACTIVE)
                .count();

        long completed = allCandidates.stream()
                .filter(c -> c.getTrainingStatus() == TrainingStatus.COMPLETED)
                .count();

        long archived = allCandidates.stream()
                .filter(c -> c.getTrainingStatus() == TrainingStatus.DROPPED)
                .count();

        drivingLabel.setText(String.valueOf(active));
        theoryLabel.setText(String.valueOf(completed));
        passedLabel.setText(String.valueOf(completed));
        archivedLabel.setText(String.valueOf(archived));

        pageInfoLabel.setText(
                "Prikazano " + candidates.size()
                        + " od " + allCandidates.size() + " kandidata"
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

        Label jmbg = new Label(candidate.getJmbg());
        jmbg.getStyleClass().add("candidate-secondary-name");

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

        Label theory = new Label("—");
        Label driving = new Label("—");
        Label documents = new Label("—");

        Label status = new Label(
                switch (candidate.getTrainingStatus()) {
                    case ACTIVE -> "Aktivan";
                    case COMPLETED -> "Završen";
                    case DROPPED -> "Odustao";
                }
        );
        status.getStyleClass().add("status-badge");

        Button detailsButton = new Button("Detalji");
        Button editButton = new Button("Uredi");
        Button deleteButton = new Button("Obriši");

        detailsButton.setOnAction(e -> openCandidateDetails(candidate));
        editButton.setOnAction(e -> openCandidateEdit(candidate));
        deleteButton.setOnAction(e -> deleteCandidate(candidate));

        HBox actions = new HBox(5, detailsButton, editButton, deleteButton);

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
        openCandidateDialog();
        candidateDialogController.prepareDetailsCandidate(candidate);
    }

    private void openCandidateEdit(Candidate candidate) {
        openCandidateDialog();
        candidateDialogController.prepareEditCandidate(candidate);
    }

    private void deleteCandidate(Candidate candidate) {
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Brisanje kandidata");
        confirmation.setHeaderText("Da li ste sigurni?");
        confirmation.setContentText(
                "Kandidat " + candidate.getFirstName() + " "
                        + candidate.getLastName()
                        + " bit će obrisan."
        );

        confirmation.showAndWait().ifPresent(response -> {
            if (response == javafx.scene.control.ButtonType.OK) {
                try {
                    if (candidateDAO.deleteById(candidate.getCandidateId())) {
                        loadCandidates();

                        Alert successAlert = new Alert(Alert.AlertType.INFORMATION);
                        successAlert.setTitle("Uspješno");
                        successAlert.setHeaderText(null);
                        successAlert.setContentText(
                                "Kandidat je uspješno obrisan."
                        );
                        successAlert.showAndWait();

                    } else {
                        showCandidateError(
                                "Kandidat nije obrisan.",
                                null
                        );
                    }
                } catch (Exception exception) {
                    showCandidateError(
                            "Greška prilikom brisanja kandidata.",
                            exception
                    );
                }
            }
        });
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
