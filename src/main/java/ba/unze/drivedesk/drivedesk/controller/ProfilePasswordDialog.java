
package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.dao.UserDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLUserDAO;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.security.PasswordHasher;
import ba.unze.drivedesk.drivedesk.service.UserSession;

import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

import java.util.Optional;
import java.util.function.Function;

/**
 * Dijalog za stvarnu promjenu korisničke lozinke.
 */
final class ProfilePasswordDialog {

    private ProfilePasswordDialog() {}

    static void show(Window owner, boolean english) {

        Function<String, String> tr =
                text -> ProfileLanguage.text(text, english);

        UserDAO userDAO = new MySQLUserDAO();

        Stage stage = new Stage(StageStyle.TRANSPARENT);
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);

        VBox root = new VBox();
        root.setPrefWidth(440);
        root.getStyleClass().addAll(
                "candidate-drawer-content",
                "profile-edit-dialog"
        );

        root.getStylesheets().add(ProfilePasswordDialog.class.getResource(
                "/ba/unze/drivedesk/drivedesk/css/kandidat-dialog.css"
        ).toExternalForm());

        root.getStylesheets().add(ProfilePasswordDialog.class.getResource(
                "/ba/unze/drivedesk/drivedesk/css/profile-dialog.css"
        ).toExternalForm());

        SVGPath key = new SVGPath();
        key.setContent("M8 11V8a4 4 0 0 1 8 0v3 M5 11h14v10H5z M12 15v3");
        key.getStyleClass().add("drawer-header-svg");

        StackPane icon = new StackPane(key);
        icon.getStyleClass().add("drawer-header-icon");

        VBox titles = new VBox(
                3,
                label(tr.apply("Promijeni lozinku"), "drawer-title"),
                label(
                        tr.apply("Unesite podatke za promjenu lozinke"),
                        "drawer-subtitle"
                )
        );

        HBox.setHgrow(titles, javafx.scene.layout.Priority.ALWAYS);

        Button close = button("×", "drawer-close-button");
        close.setOnAction(event -> stage.close());

        HBox header = new HBox(11, icon, titles, close);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("drawer-header");

        PasswordField current =
                field(tr.apply("Unesite staru lozinku"));

        PasswordField next =
                field(tr.apply("Unesite novu lozinku"));

        PasswordField repeat =
                field(tr.apply("Ponovite novu lozinku"));

        VBox section = new VBox(
                10,
                label(tr.apply("Podaci za promjenu"), "section-title"),
                labeled(tr.apply("Trenutna lozinka"), current),
                labeled(tr.apply("Nova lozinka"), next),
                labeled(tr.apply("Ponovi novu lozinku"), repeat)
        );

        section.getStyleClass().add("form-section");

        VBox body = new VBox(section);
        body.getStyleClass().add("candidate-form-body");

        Button cancel = button(
                tr.apply("Odustani"),
                "secondary-button"
        );

        cancel.setOnAction(event -> stage.close());

        Button change = button(
                tr.apply("Promijeni lozinku"),
                "primary-button"
        );

        change.setOnAction(event -> {

            // 1. Provjera unesenih podataka.

            String currentPassword = current.getText();
            String newPassword = next.getText();
            String repeatedPassword = repeat.getText();

            if (currentPassword == null || currentPassword.isBlank()) {
                showError(
                        stage,
                        tr.apply("Greška"),
                        tr.apply("Unesite trenutnu lozinku.")
                );
                current.requestFocus();
                return;
            }

            if (newPassword == null || newPassword.isBlank()) {
                showError(
                        stage,
                        tr.apply("Greška"),
                        tr.apply("Unesite novu lozinku.")
                );
                next.requestFocus();
                return;
            }

            if (newPassword.length() < 8) {
                showError(
                        stage,
                        tr.apply("Greška"),
                        tr.apply("Nova lozinka mora imati najmanje 8 znakova.")
                );
                next.requestFocus();
                return;
            }

            if (!newPassword.equals(repeatedPassword)) {
                showError(
                        stage,
                        tr.apply("Greška"),
                        tr.apply("Nove lozinke se ne podudaraju.")
                );
                repeat.requestFocus();
                return;
            }

            // 2. Dohvatanje trenutno prijavljenog korisnika.

            User currentUser = UserSession.getCurrentUser();

            if (currentUser == null) {
                showError(
                        stage,
                        tr.apply("Greška"),
                        tr.apply("Nije pronađen prijavljeni korisnik.")
                );
                return;
            }

            try {

                // 3. Dohvatanje korisnika i postojećeg hash-a iz baze.

                Optional<User> databaseUser =
                        userDAO.findByUsername(currentUser.getUsername());

                if (databaseUser.isEmpty()) {
                    showError(
                            stage,
                            tr.apply("Greška"),
                            tr.apply("Korisnik nije pronađen u bazi.")
                    );
                    return;
                }

                User user = databaseUser.get();

                // 4. Provjera trenutne lozinke pomoću BCrypt-a.

                boolean currentPasswordValid =
                        PasswordHasher.verifyPassword(
                                currentPassword,
                                user.getPasswordHash()
                        );

                if (!currentPasswordValid) {
                    showError(
                            stage,
                            tr.apply("Greška"),
                            tr.apply("Trenutna lozinka nije ispravna.")
                    );
                    current.clear();
                    current.requestFocus();
                    return;
                }

                // 5. Provjera da nova lozinka nije ista kao stara.

                if (PasswordHasher.verifyPassword(
                        newPassword,
                        user.getPasswordHash()
                )) {
                    showError(
                            stage,
                            tr.apply("Greška"),
                            tr.apply("Nova lozinka mora biti drugačija od trenutne.")
                    );
                    next.clear();
                    repeat.clear();
                    next.requestFocus();
                    return;
                }

                // 6. Potvrda korisnika prije spremanja.

                Alert confirmation = new Alert(
                        Alert.AlertType.CONFIRMATION
                );

                confirmation.initOwner(stage);
                confirmation.setTitle(tr.apply("Potvrda"));
                confirmation.setHeaderText(null);
                confirmation.setContentText(
                        tr.apply("Jeste li sigurni da želite promijeniti lozinku?")
                );

                ButtonType yes = new ButtonType(
                        tr.apply("Da"),
                        javafx.scene.control.ButtonBar.ButtonData.YES
                );

                ButtonType no = new ButtonType(
                        tr.apply("Ne"),
                        javafx.scene.control.ButtonBar.ButtonData.NO
                );

                confirmation.getButtonTypes().setAll(yes, no);

                Optional<ButtonType> choice =
                        confirmation.showAndWait();

                if (choice.isEmpty() || choice.get() != yes) {
                    return;
                }

                // 7. Kreiranje novog BCrypt hash-a.

                String newPasswordHash =
                        PasswordHasher.hashPassword(newPassword);

                // 8. Spremanje novog hash-a u MySQL bazu.

                userDAO.updatePasswordHash(
                        user.getUserId(),
                        newPasswordHash
                );

                // 9. Poruka o uspješnoj promjeni.

                Alert success = new Alert(Alert.AlertType.INFORMATION);
                success.initOwner(stage);
                success.setTitle(tr.apply("Uspjeh"));
                success.setHeaderText(null);
                success.setContentText(
                        tr.apply("Lozinka je uspješno promijenjena.")
                );
                success.showAndWait();

                stage.close();

            } catch (Exception e) {

                showError(
                        stage,
                        tr.apply("Greška"),
                        tr.apply("Došlo je do greške prilikom promjene lozinke.")
                );
            }
        });

        HBox footer = new HBox(9, cancel, change);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.getStyleClass().add("drawer-footer");

        root.getChildren().addAll(header, body, footer);

        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);

        scene.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                stage.close();
            }
        });

        stage.setScene(scene);

        stage.setOnShown(event -> {

            var screens = Screen.getScreensForRectangle(
                    owner.getX(),
                    owner.getY(),
                    owner.getWidth(),
                    owner.getHeight()
            );

            var bounds = (
                    screens.isEmpty()
                            ? Screen.getPrimary()
                            : screens.get(0)
            ).getVisualBounds();

            stage.setX(bounds.getMaxX() - stage.getWidth() - 16);
            stage.setY(bounds.getMaxY() - stage.getHeight() - 16);

            current.requestFocus();
        });

        stage.showAndWait();
    }

    private static void showError(
            Window owner,
            String title,
            String message
    ) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.initOwner(owner);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private static PasswordField field(String prompt) {

        PasswordField field = new PasswordField();
        field.setPromptText(prompt);
        field.getStyleClass().add("form-field");

        return field;
    }

    private static VBox labeled(
            String title,
            PasswordField field
    ) {
        return new VBox(4, label(title, "field-label"), field);
    }

    private static Label label(String text, String style) {

        Label label = new Label(text);
        label.getStyleClass().add(style);

        return label;
    }

    private static Button button(String text, String style) {

        Button button = new Button(text);
        button.getStyleClass().add(style);

        return button;
    }
}
