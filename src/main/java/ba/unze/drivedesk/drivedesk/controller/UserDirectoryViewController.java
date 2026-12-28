package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.dao.MySQLUserDAO;
import ba.unze.drivedesk.drivedesk.dao.UserDAO;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.security.PasswordHasher;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.TranslateTransition;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.List;
import java.util.Optional;

public class UserDirectoryViewController {

    @FXML private VBox pageContent;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> roleFilter;
    @FXML private ComboBox<String> statusFilter;
    @FXML private VBox usersList;
    @FXML private HBox statsRow;

    @FXML private Label countLabel;
    @FXML private Label footerLabel;

    @FXML private Label totalUsersValue;
    @FXML private Label activeUsersValue;
    @FXML private Label adminUsersValue;
    @FXML private Label instructorUsersValue;

    private final UserDAO userDAO = new MySQLUserDAO();

    @FXML
    private void initialize() {

        statsRow.getChildren().forEach(CardHoverEffects::attach);

        roleFilter.getItems().setAll(
                "Sve uloge",
                "Administrator",
                "Instruktor"
        );

        statusFilter.getItems().setAll(
                "Svi statusi",
                "Aktivan",
                "Deaktiviran"
        );

        roleFilter.setValue("Sve uloge");
        statusFilter.setValue("Svi statusi");

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) -> filterUsers()
        );

        roleFilter.valueProperty().addListener(
                (observable, oldValue, newValue) -> filterUsers()
        );

        statusFilter.valueProperty().addListener(
                (observable, oldValue, newValue) -> filterUsers()
        );

        loadUsers();
        playEntranceAnimation();
    }

    private void playEntranceAnimation() {

        int index = 0;

        for (Node node : pageContent.getChildren()) {

            node.setOpacity(0);
            node.setTranslateY(10);

            FadeTransition fade = new FadeTransition(
                    Duration.millis(280), node
            );

            fade.setFromValue(0);
            fade.setToValue(1);
            fade.setInterpolator(Interpolator.EASE_OUT);

            TranslateTransition rise = new TranslateTransition(
                    Duration.millis(280), node
            );

            rise.setFromY(10);
            rise.setToY(0);
            rise.setInterpolator(Interpolator.EASE_OUT);

            ParallelTransition entrance =
                    new ParallelTransition(fade, rise);

            entrance.setDelay(Duration.millis(index++ * 55L));
            entrance.play();
        }
    }

    private void loadUsers() {

        try {
            List<User> allUsers = userDAO.findAll();

            updateStatistics(allUsers);
            filterUsers();

        } catch (RuntimeException e) {
            showError("Greška prilikom učitavanja korisnika", e);
        }
    }

    private void updateStatistics(List<User> users) {

        long total = users.size();

        long active = users.stream()
                .filter(User::isActive)
                .count();

        long admins = users.stream()
                .filter(user -> "ADMIN".equalsIgnoreCase(user.getRoleName()))
                .count();

        long instructors = users.stream()
                .filter(user -> "EMPLOYEE".equalsIgnoreCase(user.getRoleName()))
                .count();

        totalUsersValue.setText(String.valueOf(total));
        activeUsersValue.setText(String.valueOf(active));
        adminUsersValue.setText(String.valueOf(admins));
        instructorUsersValue.setText(String.valueOf(instructors));
    }

    private void filterUsers() {

        try {

            String search = searchField.getText();

            String role = switch (roleFilter.getValue()) {
                case "Administrator" -> "ADMIN";
                case "Instruktor" -> "EMPLOYEE";
                default -> null;
            };

            Boolean active = switch (statusFilter.getValue()) {
                case "Aktivan" -> true;
                case "Deaktiviran" -> false;
                default -> null;
            };

            List<User> filteredUsers = userDAO.findFiltered(
                    search,
                    role,
                    active
            );

            renderUsers(filteredUsers);

        } catch (RuntimeException e) {
            showError("Greška prilikom filtriranja korisnika", e);
        }
    }

    private void renderUsers(List<User> users) {

        usersList.getChildren().clear();

        for (User user : users) {
            usersList.getChildren().add(createUserRow(user));
        }

        int count = users.size();

        countLabel.setText(count + (count == 1
                ? " korisnik"
                : " korisnika"));

        footerLabel.setText(
                "Prikazano " + count + " korisnika"
        );
    }

    private GridPane createUserRow(User user) {

        GridPane row = new GridPane();

        row.getStyleClass().add("table-row");
        row.setHgap(10);
        row.setPadding(new Insets(10, 8, 10, 8));
        row.setMaxWidth(Double.MAX_VALUE);

        double[] widths = {25, 18, 16, 10, 13, 18};

        for (double width : widths) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(width);
            row.getColumnConstraints().add(column);
        }

        String fullName = user.getFullName();

        String displayName = fullName.isBlank()
                ? user.getUsername()
                : fullName;

        String secondaryText = user.getEmail() == null
                || user.getEmail().isBlank()
                ? "Korisnički račun"
                : user.getEmail();

        // Korisnik
        HBox identity = new HBox(10);
        identity.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        javafx.scene.layout.StackPane avatar =
                new javafx.scene.layout.StackPane();

        avatar.getStyleClass().add("avatar-circle");

        Label initials = new Label(getInitials(displayName));
        initials.getStyleClass().add("avatar-text");

        avatar.getChildren().add(initials);

        VBox nameBox = new VBox(2);

        Label nameLabel = new Label(displayName);
        nameLabel.getStyleClass().add("cell-name");

        Label emailLabel = new Label(secondaryText);
        emailLabel.getStyleClass().add("cell-muted");

        nameBox.getChildren().addAll(nameLabel, emailLabel);
        identity.getChildren().addAll(avatar, nameBox);

        row.add(identity, 0, 0);

        // Korisničko ime
        Label usernameLabel = new Label(user.getUsername());
        usernameLabel.getStyleClass().add("cell-text");

        row.add(usernameLabel, 1, 0);

        // Uloga
        Label roleLabel = new Label(
                "ADMIN".equalsIgnoreCase(user.getRoleName())
                        ? "Administrator"
                        : "Instruktor"
        );

        roleLabel.getStyleClass().addAll(
                "pill",
                "ADMIN".equalsIgnoreCase(user.getRoleName())
                        ? "pill-purple"
                        : "pill-blue"
        );

        row.add(roleLabel, 2, 0);

        // ID korisnika
        Label idLabel = new Label("#" + user.getUserId());
        idLabel.getStyleClass().add("cell-text");

        row.add(idLabel, 3, 0);

        // Status
        Label statusLabel = new Label(
                user.isActive() ? "Aktivan" : "Deaktiviran"
        );

        statusLabel.getStyleClass().add("pill");

        if (user.isActive()) {
            statusLabel.getStyleClass().add("pill-green");
        }

        row.add(statusLabel, 4, 0);

        // Akcije
        HBox actions = new HBox(5);
        actions.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Button editButton = new Button("Uredi");
        editButton.getStyleClass().add("row-icon-button");
        editButton.setOnAction(event -> editUser(user));

        Button deleteButton = new Button("Obriši");
        deleteButton.getStyleClass().add("row-icon-button");
        deleteButton.setOnAction(event -> deleteUser(user));

        actions.getChildren().addAll(editButton, deleteButton);

        row.add(actions, 5, 0);

        return row;
    }

    private String getInitials(String name) {

        if (name == null || name.isBlank()) {
            return "?";
        }

        String[] parts = name.trim().split("\\s+");

        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase();
        }

        return (
                parts[0].substring(0, 1)
                        + parts[parts.length - 1].substring(0, 1)
        ).toUpperCase();
    }

    @FXML
    private void addUser() {

        Optional<User> result = showUserDialog(null);

        result.ifPresent(user -> {

            try {
                userDAO.insert(user);

                loadUsers();

                showInformation(
                        "Korisnik je uspješno dodan."
                );

            } catch (RuntimeException e) {
                showError("Greška prilikom dodavanja korisnika", e);
            }
        });
    }

    private void editUser(User existingUser) {

        Optional<User> result = showUserDialog(existingUser);

        result.ifPresent(user -> {

            try {
                userDAO.update(user);

                loadUsers();

                showInformation(
                        "Podaci o korisniku su uspješno ažurirani."
                );

            } catch (RuntimeException e) {
                showError("Greška prilikom uređivanja korisnika", e);
            }
        });
    }
    private boolean confirmAccountStatusChange(
            User existingUser,
            boolean newStatus
    ) {

        User currentUser = UserSession.getCurrentUser();

        if (currentUser == null
                || !"ADMIN".equalsIgnoreCase(
                currentUser.getRoleName()
        )) {

            showWarning(
                    "Nemate dozvolu za promjenu statusa računa."
            );

            return false;
        }

        if (!newStatus
                && currentUser.getUserId()
                == existingUser.getUserId()) {

            showWarning(
                    "Ne možete deaktivirati vlastiti korisnički račun."
            );

            return false;
        }

        Alert confirmation =
                new Alert(Alert.AlertType.CONFIRMATION);

        confirmation.setTitle("Promjena statusa računa");

        confirmation.setHeaderText(
                newStatus
                        ? "Aktiviranje korisničkog računa"
                        : "Deaktiviranje korisničkog računa"
        );

        String message;

        if (newStatus) {

            message = "Želite li aktivirati račun \""
                    + existingUser.getUsername()
                    + "\"?\n\n"
                    + "Korisniku će ponovo biti omogućena prijava.";

        } else {

            message = "Želite li deaktivirati račun \""
                    + existingUser.getUsername()
                    + "\"?\n\n"
                    + "Korisniku će biti onemogućena prijava, "
                    + "ali će njegovi podaci ostati sačuvani.";

            if ("EMPLOYEE".equalsIgnoreCase(
                    existingUser.getRoleName())) {

                message += "\n\nDodijeljeni kandidati, časovi "
                        + "i prethodna evidencija ostaju sačuvani.";
            }
        }

        confirmation.setContentText(message);

        if (searchField.getScene() != null) {
            confirmation.initOwner(
                    searchField.getScene().getWindow()
            );
        }

        return confirmation.showAndWait()
                .orElse(ButtonType.CANCEL) == ButtonType.OK;
    }
    private Optional<User> showUserDialog(User existingUser) {

        boolean newUser = existingUser == null;

        Dialog<User> dialog = new Dialog<>();

        dialog.setTitle(newUser
                ? "Dodavanje korisnika"
                : "Uređivanje korisnika");

        dialog.setHeaderText(newUser
                ? "Unesite podatke novog korisničkog računa."
                : "Izmijenite podatke korisničkog računa.");

        if (searchField.getScene() != null) {
            dialog.initOwner(searchField.getScene().getWindow());
        }

        ButtonType saveType = new ButtonType(
                "Sačuvaj",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                saveType,
                ButtonType.CANCEL
        );

        GridPane form = new GridPane();

        form.setHgap(12);
        form.setVgap(10);
        form.setPadding(new Insets(15));

        TextField usernameField = new TextField();
        usernameField.setPromptText("Korisničko ime");

        ComboBox<String> roleBox = new ComboBox<>();
        roleBox.getItems().setAll(
                "Administrator",
                "Instruktor"
        );
        roleBox.setMaxWidth(Double.MAX_VALUE);

        TextField firstNameField = new TextField();
        firstNameField.setPromptText("Ime");

        TextField lastNameField = new TextField();
        lastNameField.setPromptText("Prezime");

        TextField phoneField = new TextField();
        phoneField.setPromptText("Telefon");

        TextField emailField = new TextField();
        emailField.setPromptText("E-mail");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Lozinka");

        CheckBox activeCheck = new CheckBox("Aktivan račun");

        if (newUser) {

            usernameField.clear();
            roleBox.setValue("Administrator");
            activeCheck.setSelected(true);

        } else {

            usernameField.setText(existingUser.getUsername());

            roleBox.setValue(
                    "ADMIN".equalsIgnoreCase(existingUser.getRoleName())
                            ? "Administrator"
                            : "Instruktor"
            );

            firstNameField.setText(
                    existingUser.getFirstName() == null
                            ? ""
                            : existingUser.getFirstName()
            );

            lastNameField.setText(
                    existingUser.getLastName() == null
                            ? ""
                            : existingUser.getLastName()
            );

            phoneField.setText(
                    existingUser.getPhone() == null
                            ? ""
                            : existingUser.getPhone()
            );

            emailField.setText(
                    existingUser.getEmail() == null
                            ? ""
                            : existingUser.getEmail()
            );

            activeCheck.setSelected(existingUser.isActive());
        }

        Label firstNameLabel = new Label("Ime:");
        Label lastNameLabel = new Label("Prezime:");
        Label phoneLabel = new Label("Telefon:");
        Label emailLabel = new Label("E-mail:");

        int row = 0;

        form.add(new Label("Korisničko ime:"), 0, row);
        form.add(usernameField, 1, row++);

        form.add(new Label("Uloga:"), 0, row);
        form.add(roleBox, 1, row++);

        if (newUser) {
            form.add(new Label("Lozinka:"), 0, row);
            form.add(passwordField, 1, row++);
        }

        form.add(firstNameLabel, 0, row);
        form.add(firstNameField, 1, row++);

        form.add(lastNameLabel, 0, row);
        form.add(lastNameField, 1, row++);

        form.add(phoneLabel, 0, row);
        form.add(phoneField, 1, row++);

        form.add(emailLabel, 0, row);
        form.add(emailField, 1, row++);

        form.add(activeCheck, 1, row);

        Runnable updateInstructorFields = () -> {

            boolean instructor = "Instruktor".equals(roleBox.getValue());

            firstNameLabel.setVisible(instructor);
            firstNameLabel.setManaged(instructor);
            firstNameField.setVisible(instructor);
            firstNameField.setManaged(instructor);

            lastNameLabel.setVisible(instructor);
            lastNameLabel.setManaged(instructor);
            lastNameField.setVisible(instructor);
            lastNameField.setManaged(instructor);

            phoneLabel.setVisible(instructor);
            phoneLabel.setManaged(instructor);
            phoneField.setVisible(instructor);
            phoneField.setManaged(instructor);

            emailLabel.setVisible(instructor);
            emailLabel.setManaged(instructor);
            emailField.setVisible(instructor);
            emailField.setManaged(instructor);
        };

        roleBox.valueProperty().addListener(
                (observable, oldValue, newValue) ->
                        updateInstructorFields.run()
        );

        updateInstructorFields.run();

        dialog.getDialogPane().setContent(form);

        Button saveButton = (Button) dialog.getDialogPane()
                .lookupButton(saveType);

        saveButton.addEventFilter(ActionEvent.ACTION, event -> {

            // Postojeća validacija korisničkog imena
            if (usernameField.getText().isBlank()) {

                showWarning("Korisničko ime je obavezno.");
                event.consume();

                return;
            }

            if (newUser && passwordField.getText().isBlank()) {

                showWarning("Lozinka je obavezna.");
                event.consume();

                return;
            }

            if ("Instruktor".equals(roleBox.getValue())) {

                if (firstNameField.getText().isBlank()
                        || lastNameField.getText().isBlank()) {

                    showWarning(
                            "Ime i prezime instruktora su obavezni."
                    );

                    event.consume();

                    return;
                }
            }

            if (!newUser
                    && activeCheck.isSelected()
                    != existingUser.isActive()) {

                boolean newStatus = activeCheck.isSelected();

                boolean confirmed = confirmAccountStatusChange(
                        existingUser,
                        newStatus
                );

                if (!confirmed) {

                    event.consume();

                    return;
                }
            }
        });

        dialog.setResultConverter(button -> {

            if (button != saveType) {
                return null;
            }

            User user = newUser
                    ? new User()
                    : existingUser;

            user.setUsername(usernameField.getText().trim());

            user.setRoleName(
                    "Administrator".equals(roleBox.getValue())
                            ? "ADMIN"
                            : "EMPLOYEE"
            );

            user.setActive(activeCheck.isSelected());

            if ("EMPLOYEE".equals(user.getRoleName())) {

                user.setFirstName(firstNameField.getText().trim());
                user.setLastName(lastNameField.getText().trim());

                user.setPhone(phoneField.getText().trim());
                user.setEmail(emailField.getText().trim());
            }

            if (newUser) {
                user.setPasswordHash(
                        PasswordHasher.hashPassword(
                                passwordField.getText()
                        )
                );
            }

            return user;
        });

        return dialog.showAndWait();
    }

    private void deleteUser(User user) {

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);

        confirmation.setTitle("Brisanje korisnika");
        confirmation.setHeaderText("Da li ste sigurni?");
        confirmation.setContentText(
                "Korisnik \"" + user.getUsername()
                        + "\" bit će obrisan iz sistema."
        );

        Optional<ButtonType> answer = confirmation.showAndWait();

        if (answer.isEmpty()
                || answer.get() != ButtonType.OK) {
            return;
        }

        try {

            userDAO.deleteById(user.getUserId());

            loadUsers();

            showInformation("Korisnik je uspješno obrisan.");

        } catch (RuntimeException e) {

            showError(
                    "Korisnika nije moguće obrisati. "
                            + "Možda postoje povezani podaci.",
                    e
            );
        }
    }

    @FXML
    private void clearFilters() {

        searchField.clear();
        roleFilter.setValue("Sve uloge");
        statusFilter.setValue("Svi statusi");

        filterUsers();
    }

    @FXML
    private void refreshUsers() {
        loadUsers();
    }

    private void showInformation(String message) {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Informacija");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showWarning(String message) {

        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Provjera podataka");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showError(String title, RuntimeException exception) {

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Greška");
        alert.setHeaderText(title);
        alert.setContentText(exception.getMessage());
        alert.showAndWait();
    }
}