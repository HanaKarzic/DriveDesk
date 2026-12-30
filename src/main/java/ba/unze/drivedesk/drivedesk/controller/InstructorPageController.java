
package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.service.ThemeManager;

import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.PasswordField;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

public class InstructorPageController {

    @FXML private VBox pageContent;
    @FXML private StackPane instructorPageRoot;

    @FXML private void openFleet() {
        var user = ba.unze.drivedesk.drivedesk.service.UserSession.getCurrentUser();
        if (user == null || !user.isActive() || !"ADMIN".equalsIgnoreCase(user.getRoleName())) return;
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource(
                    "/ba/unze/drivedesk/drivedesk/vozni-park.fxml"));
            javafx.scene.Parent fleet = loader.load();
            Button back = new Button("← Instruktori");
            back.getStyleClass().add("toolbar-button");
            VBox screen = new VBox(8, back, fleet);
            screen.getStyleClass().add("candidate-content");
            VBox.setVgrow(fleet, Priority.ALWAYS);
            back.setOnAction(event -> {
                instructorPageRoot.getChildren().remove(screen);
                pageContent.setManaged(true);
                pageContent.setVisible(true);
                ThemeManager.install(instructorPageRoot.getScene());
            });
            pageContent.setVisible(false);
            pageContent.setManaged(false);
            instructorPageRoot.getChildren().add(screen);
            ThemeManager.install(instructorPageRoot.getScene());
        } catch (Exception ex) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "Vozni park nije moguće otvoriti: " + ex.getMessage());
            alert.showAndWait();
        }
    }

    @FXML private GridPane tableHeader;
    @FXML private VBox instructorsList;
    @FXML private VBox emptyState;

    @FXML private StackPane instructorOverlay;
    @FXML private VBox instructorDrawer;
    @FXML private VBox instructorDialog;

    @FXML private Label dialogTitle;
    @FXML private TextField nameField;
    @FXML private TextField jmbgField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private TextField categoriesField;
    @FXML private TextField vehicleField;
    @FXML private TextField candidatesField;
    @FXML private ComboBox<String> statusField;

    @FXML private Button dialogSaveButton;
    @FXML private Button dialogCancelButton;

    @FXML private Label totalLabel;
    @FXML private Label activeLabel;
    @FXML private Label inactiveLabel;
    @FXML private Label candidatesLabel;
    @FXML private Label lessonsLabel;
    @FXML private Label pageInfoLabel;

    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private ComboBox<String> statusFilter;
    @FXML private ComboBox<String> loadFilter;

    @FXML private ComboBox<String> perPageCombo;
    @FXML private Button applyFiltersButton;
    @FXML private Button clearFiltersButton;
    @FXML private Button prevPageButton;
    @FXML private Button nextPageButton;

    private List<Instructor> instructors = new ArrayList<>();

    private int currentPage = 0;
    private int pageSize = 10;
    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();
    private Instructor selectedInstructor;

    @FXML
    private void initialize() {
        instructorOverlay.setManaged(false);

        centerHeaders();
        clearForm();

        applyFiltersButton.setOnAction(event -> applyFilters());

        clearFiltersButton.setOnAction(event -> clearFilters());

        prevPageButton.setOnAction(event -> {
            if (currentPage > 0) {
                currentPage--;
                displayInstructors(instructors);
            }
        });

        nextPageButton.setOnAction(event -> {
            int totalPages = (int) Math.ceil(
                    (double) instructors.size() / pageSize
            );

            if (currentPage + 1 < totalPages) {
                currentPage++;
                displayInstructors(instructors);
            }
        });

        perPageCombo.setOnAction(event -> {
            String selected = perPageCombo.getValue();

            if (selected != null) {
                pageSize = Integer.parseInt(selected);
                currentPage = 0;
                displayInstructors(instructors);
            }
        });

        loadInstructors();
        playEntranceAnimation();
    }

    private void loadInstructors() {
        try {
            List<Instructor> allInstructors = instructorDAO.findAll();

            if (allInstructors == null) {
                allInstructors = new ArrayList<>();
            }

            updateStatistics(allInstructors);

            applyFilters();

        } catch (RuntimeException exception) {
            instructors = new ArrayList<>();
            displayInstructors(instructors);

            showError(
                    "Učitavanje instruktora nije uspjelo.",
                    exception
            );
        }
    }
    // Koristi postojecu pretragu; nema novog ekrana ni dupliciranja filtera.
    void showDashboardInstructor(String name) {
        searchField.setText(name);
        applyFilters();
    }

    private void applyFilters() {

        try {
            String searchText = searchField.getText();

            String category = categoryFilter.getValue();

            if (category == null || category.equals("Sve")) {
                category = null;
            }

            Boolean active = null;

            String selectedStatus = statusFilter.getValue();

            if ("Aktivan".equals(selectedStatus)) {
                active = true;
            } else if ("Neaktivan".equals(selectedStatus)) {
                active = false;
            }

            Boolean hasCandidates = null;

            String selectedLoad = loadFilter.getValue();

            if ("Sa kandidatima".equals(selectedLoad)) {
                hasCandidates = true;
            } else if ("Bez kandidata".equals(selectedLoad)) {
                hasCandidates = false;
            }

            instructors = instructorDAO.findFiltered(
                    searchText,
                    category,
                    active,
                    hasCandidates
            );

            if (instructors == null) {
                instructors = new ArrayList<>();
            }

            currentPage = 0;

            displayInstructors(instructors);

        } catch (RuntimeException exception) {

            showError(
                    "Filtriranje instruktora nije uspjelo.",
                    exception
            );
        }
    }

    private void clearFilters() {

        searchField.clear();

        categoryFilter.setValue("Sve");
        statusFilter.setValue("Svi statusi");
        loadFilter.setValue("Sve");

        currentPage = 0;

        applyFilters();
    }
    private void displayInstructors(List<Instructor> data) {

        int total = data.size();

        if (total == 0) {

            instructorsList.getChildren().setAll(emptyState);

            emptyState.setVisible(true);
            emptyState.setManaged(true);

            pageInfoLabel.setText(
                    "Prikazano 0 od 0 instruktora"
            );

            prevPageButton.setDisable(true);
            nextPageButton.setDisable(true);

            return;
        }

        int totalPages = (int) Math.ceil(
                (double) total / pageSize
        );

        if (currentPage >= totalPages) {
            currentPage = totalPages - 1;
        }

        int startIndex = currentPage * pageSize;

        int endIndex = Math.min(
                startIndex + pageSize,
                total
        );

        List<Instructor> currentData = data.subList(
                startIndex,
                endIndex
        );

        List<Node> rows = new ArrayList<>();

        for (Instructor instructor : currentData) {
            rows.add(createInstructorRow(instructor));
        }

        instructorsList.getChildren().setAll(rows);

        emptyState.setVisible(false);
        emptyState.setManaged(false);

        pageInfoLabel.setText(
                "Prikazano "
                        + (startIndex + 1)
                        + "–"
                        + endIndex
                        + " od "
                        + total
                        + " instruktora"
        );

        prevPageButton.setDisable(currentPage == 0);

        nextPageButton.setDisable(
                currentPage >= totalPages - 1
        );
    }

    private GridPane createInstructorRow(Instructor instructor) {
        GridPane row = new GridPane();

        row.getStyleClass().add("instructor-table-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setHgap(7);

        double[] widths = {19, 14, 11, 11, 10, 7, 10, 18};

        for (double width : widths) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(width);
            column.setMinWidth(0);
            row.getColumnConstraints().add(column);
        }

        String fullName = instructor.getFirstName() + " "
                + instructor.getLastName();

        String initials = getInitials(
                instructor.getFirstName(),
                instructor.getLastName()
        );

        StackPane avatar = new StackPane(new Label(initials));
        avatar.getStyleClass().add("instructor-avatar");

        VBox personName = new VBox(
                2,
                styledLabel(fullName, "candidate-primary-name"),
                styledLabel(
                        "Instruktor",
                        "candidate-secondary-name"
                )
        );

        HBox identity = new HBox(9, avatar, personName);
        identity.setAlignment(Pos.CENTER_LEFT);
        identity.setPadding(new Insets(0, 0, 0, 9));

        addCell(row, identity, 0, Pos.CENTER_LEFT);

        String phone = displayValue(instructor.getPhone());
        String email = displayValue(instructor.getEmail());

        VBox contact = new VBox(
                2,
                styledLabel(phone, "instructor-cell-label"),
                styledLabel(email, "candidate-secondary-name")
        );

        contact.setAlignment(Pos.CENTER);
        addCell(row, contact, 1, Pos.CENTER);

        String categories = displayValue(instructor.getCategories());

        addCell(
                row,
                chip(categories, "category-badge"),
                2,
                Pos.CENTER
        );

        addCell(
                row,
                styledLabel("—", "instructor-cell-label"),
                3,
                Pos.CENTER
        );

        addCell(
                row,
                styledLabel(
                        String.valueOf(instructor.getCandidateCount()),
                        "instructor-cell-label"
                ),
                4,
                Pos.CENTER
        );

        addCell(
                row,
                styledLabel(
                        String.valueOf(instructor.getLessonCount()),
                        "instructor-cell-label"
                ),
                5,
                Pos.CENTER
        );

        String status = instructor.isActive()
                ? "Aktivan"
                : "Neaktivan";

        addCell(
                row,
                chip(status, "status-badge"),
                6,
                Pos.CENTER
        );

        HBox actions = new HBox(5);
        actions.setAlignment(Pos.CENTER);

        Button details = action(
                "Detalji",
                "details-action",
                () -> showDetails(instructor)
        );

        Button edit = action(
                "Uredi",
                "edit-action",
                () -> openEditInstructor(instructor)
        );

        Button delete = action(
                instructor.isActive() ? "Deaktiviraj" : "Aktiviraj",
                "delete-action",
                () -> toggleInstructorStatus(instructor)
        );



        actions.getChildren().addAll(details, edit, delete);

        addCell(row, actions, 7, Pos.CENTER);

        return row;
    }

    private void updateStatistics(List<Instructor> data) {
        int total = data.size();
        int active = 0;
        int candidates = 0;
        int lessons = 0;

        for (Instructor instructor : data) {
            if (instructor.isActive()) {
                active++;
            }

            candidates += instructor.getCandidateCount();
            lessons += instructor.getLessonCount();
        }

        int inactive = total - active;

        totalLabel.setText(String.valueOf(total));
        activeLabel.setText(String.valueOf(active));
        inactiveLabel.setText(String.valueOf(inactive));
        candidatesLabel.setText(String.valueOf(candidates));
        lessonsLabel.setText(String.valueOf(lessons));
    }

    private String getInitials(String firstName, String lastName) {
        String first = firstName == null || firstName.isBlank()
                ? ""
                : firstName.substring(0, 1).toUpperCase();

        String last = lastName == null || lastName.isBlank()
                ? ""
                : lastName.substring(0, 1).toUpperCase();

        return first + last;
    }

    private String displayValue(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    private void showError(String message, Exception exception) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Greška");
        alert.setHeaderText(message);
        alert.setContentText(
                exception.getMessage() == null
                        ? "Provjerite vezu s bazom podataka."
                        : exception.getMessage()
        );
        alert.showAndWait();
    }

    private void playEntranceAnimation() {
        if (pageContent == null) return;

        List<Node> children = pageContent.getChildren().stream().toList();

        for (int index = 0; index < children.size(); index++) {
            Node node = children.get(index);

            node.setOpacity(0);
            node.setTranslateY(10);

            FadeTransition fade =
                    new FadeTransition(Duration.millis(280), node);

            fade.setFromValue(0);
            fade.setToValue(1);
            fade.setInterpolator(Interpolator.EASE_OUT);

            TranslateTransition rise =
                    new TranslateTransition(Duration.millis(280), node);

            rise.setFromY(10);
            rise.setToY(0);
            rise.setInterpolator(Interpolator.EASE_OUT);

            ParallelTransition entrance =
                    new ParallelTransition(fade, rise);

            entrance.setDelay(Duration.millis(index * 55L));
            entrance.play();
        }
    }

    private void centerHeaders() {
        for (Node node : tableHeader.getChildren()) {
            Integer column = GridPane.getColumnIndex(node);

            if (node instanceof Label label && column != null) {
                label.setMaxWidth(Double.MAX_VALUE);
                GridPane.setHgrow(label, Priority.ALWAYS);

                label.setAlignment(
                        column == 0
                                ? Pos.CENTER_LEFT
                                : Pos.CENTER
                );
            }
        }
    }

    private Label styledLabel(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        return label;
    }

    private Label chip(String text, String style) {
        return styledLabel(text, style);
    }

    private Button action(
            String text,
            String style,
            Runnable operation
    ) {
        Button button = new Button(text);
        button.getStyleClass().addAll("row-action-button", style);
        button.setOnAction(event -> operation.run());
        return button;
    }

    private void addCell(
            GridPane row,
            Node content,
            int column,
            Pos alignment
    ) {
        StackPane cell = new StackPane(content);
        cell.setAlignment(alignment);
        cell.getStyleClass().add("candidate-table-cell");

        GridPane.setColumnIndex(cell, column);
        GridPane.setRowIndex(cell, 0);
        GridPane.setHgrow(cell, Priority.ALWAYS);

        row.getChildren().add(cell);
    }

    @FXML
    private void openNewInstructor() {
        selectedInstructor = null;

        clearForm();

        dialogTitle.setText("Novi instruktor");
        dialogSaveButton.setText("Sačuvaj instruktora");
        dialogSaveButton.setVisible(true);
        dialogSaveButton.setManaged(true);

        dialogCancelButton.setText("Odustani");

        setReadOnly(false);

        jmbgField.setDisable(true);
        categoriesField.setDisable(true);
        vehicleField.setDisable(true);
        candidatesField.setDisable(true);

        showDialog();
    }

    private void openEditInstructor(Instructor instructor) {
        selectedInstructor = instructor;

        nameField.setText(
                instructor.getFirstName() + " " +
                        instructor.getLastName()
        );

        phoneField.setText(
                instructor.getPhone() == null ? "" : instructor.getPhone()
        );

        emailField.setText(
                instructor.getEmail() == null ? "" : instructor.getEmail()
        );

        categoriesField.setText(
                displayValue(instructor.getCategories())
        );

        candidatesField.setText(
                String.valueOf(instructor.getCandidateCount())
        );

        statusField.setValue(
                instructor.isActive() ? "Aktivan" : "Neaktivan"
        );

        jmbgField.clear();
        vehicleField.clear();

        dialogTitle.setText("Uredi instruktora");
        dialogSaveButton.setText("Sačuvaj izmjene");
        dialogSaveButton.setVisible(true);
        dialogSaveButton.setManaged(true);

        dialogCancelButton.setText("Odustani");

        setReadOnly(false);

        jmbgField.setDisable(true);
        categoriesField.setDisable(true);
        vehicleField.setDisable(true);
        candidatesField.setDisable(true);

        showDialog();
    }

    private void showDetails(Instructor instructor) {
        nameField.setText(
                instructor.getFirstName() + " "
                        + instructor.getLastName()
        );

        jmbgField.clear();
        vehicleField.clear();

        phoneField.setText(displayValue(instructor.getPhone()));
        emailField.setText(displayValue(instructor.getEmail()));
        categoriesField.setText(
                displayValue(instructor.getCategories())
        );

        candidatesField.setText(
                String.valueOf(instructor.getCandidateCount())
        );

        statusField.setValue(
                instructor.isActive() ? "Aktivan" : "Neaktivan"
        );

        dialogTitle.setText("Detalji instruktora");

        dialogSaveButton.setVisible(false);
        dialogSaveButton.setManaged(false);

        dialogCancelButton.setText("Zatvori");

        setReadOnly(true);
        showDialog();
    }

    private void clearForm() {
        nameField.clear();
        jmbgField.clear();
        phoneField.clear();
        emailField.clear();
        categoriesField.clear();
        vehicleField.clear();
        candidatesField.clear();

        statusField.setValue("Aktivan");
    }

    private void setReadOnly(boolean readOnly) {
        nameField.setDisable(readOnly);
        jmbgField.setDisable(readOnly);
        phoneField.setDisable(readOnly);
        emailField.setDisable(readOnly);
        categoriesField.setDisable(readOnly);
        vehicleField.setDisable(readOnly);
        candidatesField.setDisable(readOnly);
        statusField.setDisable(readOnly);
    }

    private void showDialog() {
        instructorOverlay.setManaged(true);
        instructorOverlay.setOpacity(0);
        instructorOverlay.setVisible(true);

        instructorDrawer.setTranslateX(36);

        FadeTransition fade =
                new FadeTransition(Duration.millis(190), instructorOverlay);

        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setInterpolator(Interpolator.EASE_OUT);

        TranslateTransition slide =
                new TranslateTransition(Duration.millis(260), instructorDrawer);

        slide.setFromX(36);
        slide.setToX(0);
        slide.setInterpolator(
                Interpolator.SPLINE(0.16, 1.0, 0.30, 1.0)
        );

        new ParallelTransition(fade, slide).play();
    }

    @FXML
    private void closeDialog() {
        if (!instructorOverlay.isVisible()) return;

        FadeTransition fade =
                new FadeTransition(Duration.millis(150), instructorOverlay);

        fade.setFromValue(instructorOverlay.getOpacity());
        fade.setToValue(0);

        TranslateTransition slide =
                new TranslateTransition(Duration.millis(170), instructorDrawer);

        slide.setToX(36);
        slide.setInterpolator(Interpolator.EASE_IN);

        ParallelTransition close =
                new ParallelTransition(fade, slide);

        close.setOnFinished(event -> {
            instructorOverlay.setVisible(false);
            instructorOverlay.setManaged(false);
            instructorDrawer.setTranslateX(0);
        });

        close.play();
    }

    @FXML
    private void saveDialog() {

        String fullName = nameField.getText() == null
                ? ""
                : nameField.getText().trim();

        String phone = phoneField.getText() == null
                ? ""
                : phoneField.getText().trim();

        String email = emailField.getText() == null
                ? ""
                : emailField.getText().trim();

        String selectedStatus = statusField.getValue();

        // Validacija imena.
        String[] nameParts = fullName.split("\\s+", 2);

        if (nameParts.length < 2 ||
                nameParts[0].isBlank() ||
                nameParts[1].isBlank()) {

            showValidationError(
                    "Unesite ime i prezime instruktora."
            );
            return;
        }

        // Validacija e-maila.
        if (!email.isBlank() &&
                !email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {

            showValidationError(
                    "Unesite ispravnu e-mail adresu."
            );
            return;
        }

        if (selectedStatus == null) {
            showValidationError("Odaberite status instruktora.");
            return;
        }

        try {

            // DODAVANJE NOVOG INSTRUKTORA
            if (selectedInstructor == null) {

                String[] credentials = requestAccountCredentials();

                if (credentials == null) {
                    return;
                }

                Instructor instructor = new Instructor();

                instructor.setFirstName(nameParts[0]);
                instructor.setLastName(nameParts[1]);
                instructor.setPhone(phone.isBlank() ? null : phone);
                instructor.setEmail(email.isBlank() ? null : email);
                instructor.setActive(true);

                instructorDAO.createInstructorWithAccount(
                        instructor,
                        credentials[0],
                        credentials[1]
                );

                showSuccess(
                        "Instruktor i korisnički nalog uspješno su kreirani."
                );
            }

            // UREĐIVANJE POSTOJEĆEG INSTRUKTORA
            else {

                selectedInstructor.setFirstName(nameParts[0]);
                selectedInstructor.setLastName(nameParts[1]);
                selectedInstructor.setPhone(phone.isBlank() ? null : phone);
                selectedInstructor.setEmail(email.isBlank() ? null : email);

                boolean updated = instructorDAO.update(selectedInstructor);

                if (!updated) {
                    showValidationError(
                            "Podaci instruktora nisu izmijenjeni."
                    );
                    return;
                }

                boolean active = "Aktivan".equals(selectedStatus);

                instructorDAO.updateStatus(
                        selectedInstructor.getInstructorId(),
                        active
                );

                showSuccess(
                        "Podaci instruktora uspješno su izmijenjeni."
                );
            }

            closeDialog();
            loadInstructors();

        } catch (RuntimeException exception) {

            showError(
                    "Čuvanje podataka instruktora nije uspjelo.",
                    exception
            );
        }
    }
    private String[] requestAccountCredentials() {

        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("Korisnički nalog");
        dialog.setHeaderText(
                "Unesite podatke za prijavu novog instruktora."
        );

        TextField usernameField = new TextField();
        usernameField.setPromptText("Korisničko ime");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Lozinka");

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(12);
        grid.setPadding(new Insets(15));

        grid.add(new Label("Korisničko ime:"), 0, 0);
        grid.add(usernameField, 1, 0);

        grid.add(new Label("Lozinka:"), 0, 1);
        grid.add(passwordField, 1, 1);

        dialog.getDialogPane().setContent(grid);

        dialog.getDialogPane().getButtonTypes().addAll(
                ButtonType.OK,
                ButtonType.CANCEL
        );

        dialog.setResultConverter(button ->
                button == ButtonType.OK
                        ? ButtonType.OK
                        : ButtonType.CANCEL
        );

        if (dialog.showAndWait().orElse(ButtonType.CANCEL)
                != ButtonType.OK) {
            return null;
        }

        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isBlank()) {
            showValidationError(
                    "Korisničko ime je obavezno."
            );
            return null;
        }

        if (password.length() < 8) {
            showValidationError(
                    "Lozinka mora sadržavati najmanje 8 znakova."
            );
            return null;
        }

        return new String[]{username, password};
    }

    private void toggleInstructorStatus(Instructor instructor) {

        boolean newStatus = !instructor.isActive();

        String message = newStatus
                ? "Želite li aktivirati ovog instruktora?"
                : "Želite li deaktivirati ovog instruktora?";

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);

        confirmation.setTitle("Promjena statusa");
        confirmation.setHeaderText(message);
        confirmation.setContentText(
                instructor.getFirstName() + " " +
                        instructor.getLastName()
        );

        if (confirmation.showAndWait().orElse(null)
                != ButtonType.OK) {
            return;
        }

        try {

            boolean updated = instructorDAO.updateStatus(
                    instructor.getInstructorId(),
                    newStatus
            );

            if (!updated) {
                showValidationError(
                        "Status instruktora nije izmijenjen."
                );
                return;
            }

            loadInstructors();

            showSuccess(
                    newStatus
                            ? "Instruktor je aktiviran."
                            : "Instruktor je deaktiviran."
            );

        } catch (RuntimeException exception) {

            showError(
                    "Promjena statusa nije uspjela.",
                    exception
            );
        }
    }
    private void showValidationError(String message) {

        Alert alert = new Alert(Alert.AlertType.WARNING);

        alert.setTitle("Provjera podataka");
        alert.setHeaderText("Potrebna je ispravka.");
        alert.setContentText(message);

        alert.showAndWait();
    }

    private void showSuccess(String message) {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);

        alert.setTitle("Uspješno");
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }
}
