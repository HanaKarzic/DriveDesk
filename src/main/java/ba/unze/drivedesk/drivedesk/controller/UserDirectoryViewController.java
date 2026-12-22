package ba.unze.drivedesk.drivedesk.controller;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Locale;

public class UserDirectoryViewController {
    @FXML private VBox pageContent;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> roleFilter;
    @FXML private ComboBox<String> statusFilter;
    @FXML private VBox usersList;
    @FXML private javafx.scene.layout.HBox statsRow; 
    @FXML private Label countLabel;
    @FXML private Label footerLabel;
    private List<Node> rows;

    @FXML private void initialize() {
        statsRow.getChildren().forEach(CardHoverEffects::attach);
        rows = List.copyOf(usersList.getChildren());
        roleFilter.getItems().setAll("Sve uloge", "Administrator", "Instruktor");
        statusFilter.getItems().setAll("Svi statusi", "Aktivan", "Deaktiviran");
        clearFilters();
        searchField.textProperty().addListener((o, a, b) -> filter());
        roleFilter.valueProperty().addListener((o, a, b) -> filter());
        statusFilter.valueProperty().addListener((o, a, b) -> filter());
        playEntranceAnimation();
    }

    private void playEntranceAnimation() {
        int index = 0;
        for (Node node : pageContent.getChildren()) {
            node.setOpacity(0);
            node.setTranslateY(10);
            var fade = new javafx.animation.FadeTransition(javafx.util.Duration.millis(280), node);
            fade.setFromValue(0);
            fade.setToValue(1);
            fade.setInterpolator(javafx.animation.Interpolator.EASE_OUT);
            var rise = new javafx.animation.TranslateTransition(javafx.util.Duration.millis(280), node);
            rise.setFromY(10);
            rise.setToY(0);
            rise.setInterpolator(javafx.animation.Interpolator.EASE_OUT);
            var entrance = new javafx.animation.ParallelTransition(fade, rise);
            entrance.setDelay(javafx.util.Duration.millis(index++ * 55L));
            entrance.play();
        }
    }

    @FXML private void previewActivation() {
        DemoChoiceDialog.show(searchField.getScene().getWindow(), "Aktiviraj račun",
                "Jeste li sigurni da želite aktivirati račun?");
    }

    @FXML private void previewDeactivation() {
        DemoChoiceDialog.show(searchField.getScene().getWindow(), "Deaktiviraj račun",
                "Jeste li sigurni da želite deaktivirati račun?");
    }

    @FXML private void clearFilters() {
        searchField.clear();
        roleFilter.setValue("Sve uloge");
        statusFilter.setValue("Svi statusi");
        filter();
    }

    private void filter() {
        if (rows == null) return;
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        String role = roleFilter.getValue();
        String status = statusFilter.getValue();
        int count = 0;
        for (Node row : rows) {
            String text = rowText(row).toLowerCase(Locale.ROOT);
            boolean shown = text.contains(query)
                    && ("Sve uloge".equals(role) || text.contains(role.toLowerCase(Locale.ROOT)))
                    && ("Svi statusi".equals(status) || text.contains(status.toLowerCase(Locale.ROOT)));
            row.setVisible(shown);
            row.setManaged(shown);
            if (shown) count++;
        }
        countLabel.setText(count + " korisnika");
        footerLabel.setText("Prikazano " + count + " od " + rows.size() + " korisnika");
    }

    private String rowText(Node node) {
        if (node instanceof Label label) return label.getText() + " ";
        if (node instanceof javafx.scene.Parent parent) {
            StringBuilder text = new StringBuilder();
            for (Node child : parent.getChildrenUnmodifiable()) text.append(rowText(child));
            return text.toString();
        }
        return "";
    }
}
