package ba.unze.drivedesk.drivedesk.controller;

import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

/** Visual preview only. All choices are local examples and are discarded on close. */
final class DemoChoiceDialog {
    private DemoChoiceDialog() {}

    static void show(Window owner, String title, String question) {
        Stage stage = new Stage(StageStyle.TRANSPARENT);
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);

        SVGPath symbol = new SVGPath();
        symbol.setContent("M12 22s8-4 8-11V5l-8-3-8 3v6c0 7 8 11 8 11z M8 12l3 3 5-6");
        symbol.getStyleClass().add("drawer-header-svg");
        StackPane icon = new StackPane(symbol);
        icon.getStyleClass().add("drawer-header-icon");
        Label heading = new Label(title);
        heading.getStyleClass().add("drawer-title");
        Label subtitle = new Label("Demonstracijski prikaz");
        subtitle.getStyleClass().add("drawer-subtitle");
        VBox titles = new VBox(3, heading, subtitle);
        HBox.setHgrow(titles, javafx.scene.layout.Priority.ALWAYS);
        Button close = new Button("×");
        close.getStyleClass().add("drawer-close-button");
        close.setOnAction(e -> stage.close());
        HBox header = new HBox(11, icon, titles, close);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("drawer-header");

        ComboBox<String> item = choice("Primjer 1", "Primjer 2");
        ComboBox<String> reason = choice("Administrativni razlog", "Drugi razlog");
        item.setPromptText("Odaberite primjer");
        reason.setPromptText("Odaberite razlog");
        VBox form = new VBox(10, field("Odaberite primjer računa", item),
                field("Razlog", reason));
        form.getStyleClass().add("form-section");
        VBox body = new VBox(form);
        body.getStyleClass().add("candidate-form-body");

        Button cancel = new Button("Odustani");
        cancel.getStyleClass().add("secondary-button");
        cancel.setOnAction(e -> stage.close());
        Button next = new Button("U redu");
        next.getStyleClass().add("primary-button");
        next.setDisable(true);
        Runnable update = () -> next.setDisable(item.getValue() == null || reason.getValue() == null);
        item.valueProperty().addListener((o, a, b) -> update.run());
        reason.valueProperty().addListener((o, a, b) -> update.run());
        HBox footer = footer(cancel, next);

        VBox root = new VBox(header, body, footer);
        root.setPrefWidth(410);
        root.getStyleClass().add("candidate-drawer-content");
        root.getStylesheets().add(DemoChoiceDialog.class.getResource(
                "/ba/unze/drivedesk/drivedesk/css/kandidat-dialog.css").toExternalForm());
        next.setOnAction(e -> {
            Label prompt = new Label(question);
            prompt.setWrapText(true);
            prompt.getStyleClass().add("section-title");
            Label note = new Label("Ovo je samo pregled dijaloga.");
            note.getStyleClass().add("drawer-subtitle");
            body.getChildren().setAll(new VBox(8, prompt, note));
            Button no = new Button("Ne");
            no.getStyleClass().add("secondary-button");
            no.setOnAction(event -> stage.close());
            Button yes = new Button("Da");
            yes.getStyleClass().add("primary-button");
            yes.setOnAction(event -> stage.close());
            root.getChildren().setAll(header, body, footer(no, yes));
        });
        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == javafx.scene.input.KeyCode.ESCAPE) stage.close();
        });
        stage.setScene(scene);
        stage.show();
        javafx.geometry.Rectangle2D screen = javafx.stage.Screen.getScreensForRectangle(
                owner.getX(), owner.getY(), owner.getWidth(), owner.getHeight())
                .stream().findFirst().orElse(javafx.stage.Screen.getPrimary()).getVisualBounds();
        stage.setX(Math.max(screen.getMinX(), screen.getMaxX() - stage.getWidth() - 18));
        stage.setY(Math.max(screen.getMinY(), screen.getMaxY() - stage.getHeight() - 18));
    }

    private static ComboBox<String> choice(String... values) {
        ComboBox<String> box = new ComboBox<>();
        box.getItems().setAll(values);
        box.setMaxWidth(Double.MAX_VALUE);
        box.getStyleClass().add("form-field");
        return box;
    }

    private static VBox field(String title, ComboBox<String> choice) {
        Label label = new Label(title);
        label.getStyleClass().add("field-label");
        return new VBox(4, label, choice);
    }

    private static HBox footer(Button first, Button second) {
        HBox box = new HBox(8, first, second);
        box.setAlignment(Pos.CENTER_RIGHT);
        box.getStyleClass().add("drawer-footer");
        return box;
    }
}
