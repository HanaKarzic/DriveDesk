package ba.unze.drivedesk.drivedesk.controller;
import javafx.scene.control.Alert;
import java.util.function.Function;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Screen;
import javafx.stage.Window;

import java.util.function.Consumer;
import java.util.function.Function;

final class ProfileEditDialog {
    record Details(String firstName, String lastName, String email, String phone) {}

    private ProfileEditDialog() {}

    static void show(
            Window owner,
            Details details,
            boolean english,
            Function<Details, Boolean> onSave
    ) {
        Function<String, String> tr = text -> ProfileLanguage.text(text, english);
        Stage stage = new Stage(StageStyle.TRANSPARENT);
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        VBox root = new VBox();
        root.getStyleClass().add("candidate-drawer-content");
        root.getStyleClass().add("profile-edit-dialog");
        root.getStylesheets().add(ProfileEditDialog.class.getResource(
                "/ba/unze/drivedesk/drivedesk/css/kandidat-dialog.css").toExternalForm());
        root.getStylesheets().add(ProfileEditDialog.class.getResource(
                "/ba/unze/drivedesk/drivedesk/css/profile-dialog.css").toExternalForm());
        double width = 440;
        root.setPrefWidth(width);

        SVGPath person = new SVGPath();
        person.setContent("M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8z M4 21v-2a6 6 0 0 1 6-6h4a6 6 0 0 1 6 6v2");
        person.getStyleClass().add("drawer-header-svg");
        StackPane icon = new StackPane(person);
        icon.getStyleClass().add("drawer-header-icon");
        VBox titles = new VBox(3, styledLabel(tr.apply("Uredi profil"), "drawer-title"),
                styledLabel(tr.apply("Ažurirajte lične i kontakt podatke"), "drawer-subtitle"));
        HBox.setHgrow(titles, javafx.scene.layout.Priority.ALWAYS);
        Button close = button("×", "drawer-close-button");
        close.setOnAction(event -> stage.close());
        HBox header = new HBox(11, icon, titles, close);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("drawer-header");

        TextField first = field(details.firstName(), tr.apply("Unesite ime"));
        TextField last = field(details.lastName(), tr.apply("Unesite prezime"));
        TextField email = field(details.email(), tr.apply("E-mail adresa"));
        TextField phone = field(details.phone(), tr.apply("Broj telefona"));
        VBox personal = section(tr.apply("Lični podaci"), labeled(tr.apply("Ime"), first), labeled(tr.apply("Prezime"), last));
        VBox contact = section(tr.apply("Kontakt podaci"), labeled("E-mail", email), labeled(tr.apply("Telefon"), phone));
        VBox body = new VBox(10, personal, contact);
        body.getStyleClass().add("candidate-form-body");

        Button cancel = button(tr.apply("Odustani"), "secondary-button");
        cancel.setOnAction(event -> stage.close());
        Button save = button(tr.apply("Sačuvaj promjene"), "primary-button");

        save.setOnAction(event -> {

            Details updatedDetails = new Details(
                    getSafeText(first),
                    getSafeText(last),
                    getSafeText(email),
                    getSafeText(phone)
            );

            String validationError = validateDetails(updatedDetails);

            if (validationError != null) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle(tr.apply("Neispravni podaci"));
                alert.setHeaderText(null);
                alert.setContentText(validationError);
                alert.initOwner(stage);
                alert.showAndWait();
                return;
            }

            Boolean saved = onSave.apply(updatedDetails);

            if (Boolean.TRUE.equals(saved)) {
                stage.close();
            }
        });

        HBox footer = new HBox(9, cancel, save);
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
            first.requestFocus();
        });
        stage.showAndWait();
    }

    private static VBox section(String title, VBox left, VBox right) {
        GridPane grid = new GridPane();
        grid.setHgap(14);
        for (int i = 0; i < 2; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(50);
            grid.getColumnConstraints().add(column);
        }
        RowConstraints row = new RowConstraints();
        row.setVgrow(Priority.NEVER);
        grid.getRowConstraints().add(row);
        left.setAlignment(Pos.CENTER_LEFT);
        right.setAlignment(Pos.CENTER_LEFT);
        grid.add(left, 0, 0);
        grid.add(right, 1, 0);
        VBox section = new VBox(12, styledLabel(title, "section-title"), grid);
        section.getStyleClass().add("form-section");
        return section;
    }

    private static Label styledLabel(String text, String style) {
        Label label = new Label(text);
        label.getStyleClass().add(style);
        return label;
    }

    private static Button button(String text, String style) {
        Button button = new Button(text);
        button.getStyleClass().add(style);
        return button;
    }

    private static TextField field(String value, String prompt) {
        TextField field = new TextField(
                value == null ? "" : value
        );

        field.setPromptText(prompt);
        field.getStyleClass().add("form-field");

        return field;
    }
    private static String getSafeText(TextField field) {
        String value = field.getText();
        return value == null ? "" : value.trim();
    }
    private static VBox labeled(String title, TextField field) {
        return new VBox(4, styledLabel(title, "field-label"), field);
    }


    private static String validateDetails(Details details) {

        if (details.firstName() == null
                || details.firstName().isBlank()) {
            return "Ime je obavezno.";
        }

        if (details.lastName() == null
                || details.lastName().isBlank()) {
            return "Prezime je obavezno.";
        }

        if (details.firstName().length() > 50
                || details.lastName().length() > 50) {
            return "Ime i prezime mogu imati najviše 50 znakova.";
        }

        if (details.email() != null && !details.email().isBlank()) {
            String emailPattern =
                    "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

            if (!details.email().matches(emailPattern)
                    || details.email().length() > 100) {
                return "Unesite ispravnu e-mail adresu.";
            }
        }

        if (details.phone() != null && !details.phone().isBlank()) {
            String phonePattern = "^[+0-9()\\-\\s]{6,30}$";

            if (!details.phone().matches(phonePattern)) {
                return "Unesite ispravan broj telefona.";
            }
        }

        return null;
    }

}
