package ba.unze.drivedesk.drivedesk.controller;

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

import java.util.function.Function;

/** Visual preview of the password dialog. No account changes are performed. */
final class ProfilePasswordDialog {
    private ProfilePasswordDialog() {}

    static void show(Window owner, boolean english) {
        Function<String, String> tr = text -> ProfileLanguage.text(text, english);
        Stage stage = new Stage(StageStyle.TRANSPARENT);
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);

        VBox root = new VBox();
        root.setPrefWidth(440);
        root.getStyleClass().addAll("candidate-drawer-content", "profile-edit-dialog");
        root.getStylesheets().add(ProfilePasswordDialog.class.getResource(
                "/ba/unze/drivedesk/drivedesk/css/kandidat-dialog.css").toExternalForm());
        root.getStylesheets().add(ProfilePasswordDialog.class.getResource(
                "/ba/unze/drivedesk/drivedesk/css/profile-dialog.css").toExternalForm());

        SVGPath key = new SVGPath();
        key.setContent("M8 11V8a4 4 0 0 1 8 0v3 M5 11h14v10H5z M12 15v3");
        key.getStyleClass().add("drawer-header-svg");
        StackPane icon = new StackPane(key);
        icon.getStyleClass().add("drawer-header-icon");
        VBox titles = new VBox(3, label(tr.apply("Promijeni lozinku"), "drawer-title"),
                label(tr.apply("Unesite podatke za promjenu lozinke"), "drawer-subtitle"));
        HBox.setHgrow(titles, javafx.scene.layout.Priority.ALWAYS);
        Button close = button("×", "drawer-close-button");
        close.setOnAction(event -> stage.close());
        HBox header = new HBox(11, icon, titles, close);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("drawer-header");

        PasswordField current = field(tr.apply("Unesite staru lozinku"));
        PasswordField next = field(tr.apply("Unesite novu lozinku"));
        PasswordField repeat = field(tr.apply("Ponovite novu lozinku"));
        VBox section = new VBox(10,
                label(tr.apply("Podaci za promjenu"), "section-title"),
                labeled(tr.apply("Trenutna lozinka"), current),
                labeled(tr.apply("Nova lozinka"), next),
                labeled(tr.apply("Ponovi novu lozinku"), repeat));
        section.getStyleClass().add("form-section");
        VBox body = new VBox(section);
        body.getStyleClass().add("candidate-form-body");

        Button cancel = button(tr.apply("Odustani"), "secondary-button");
        cancel.setOnAction(event -> stage.close());
        Button change = button(tr.apply("Promijeni lozinku"), "primary-button");
        change.setOnAction(event -> {
            Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
            confirmation.initOwner(stage);
            confirmation.setTitle(tr.apply("Potvrda"));
            confirmation.setHeaderText(null);
            confirmation.setContentText(tr.apply("Jeste li sigurni da želite promijeniti lozinku?"));
            ButtonType yes = new ButtonType(tr.apply("Da"), javafx.scene.control.ButtonBar.ButtonData.YES);
            ButtonType no = new ButtonType(tr.apply("Ne"), javafx.scene.control.ButtonBar.ButtonData.NO);
            confirmation.getButtonTypes().setAll(yes, no);
            confirmation.showAndWait().ifPresent(choice -> {
                if (choice == yes) stage.close();
            });
        });
        HBox footer = new HBox(9, cancel, change);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.getStyleClass().add("drawer-footer");
        root.getChildren().addAll(header, body, footer);

        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        scene.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE) stage.close();
        });
        stage.setScene(scene);
        stage.setOnShown(event -> {
            var screens = Screen.getScreensForRectangle(owner.getX(), owner.getY(),
                    owner.getWidth(), owner.getHeight());
            var bounds = (screens.isEmpty() ? Screen.getPrimary() : screens.get(0)).getVisualBounds();
            stage.setX(bounds.getMaxX() - stage.getWidth() - 16);
            stage.setY(bounds.getMaxY() - stage.getHeight() - 16);
            current.requestFocus();
        });
        stage.showAndWait();
    }

    private static PasswordField field(String prompt) {
        PasswordField field = new PasswordField();
        field.setPromptText(prompt);
        field.getStyleClass().add("form-field");
        return field;
    }

    private static VBox labeled(String title, PasswordField field) {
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
