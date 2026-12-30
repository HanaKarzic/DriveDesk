package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.service.ThemeManager;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;

import java.util.function.Consumer;

public class SettingsController {
    @FXML private CheckBox darkModeToggle;
    private final Consumer<Boolean> themeListener = dark -> {
        if (darkModeToggle != null && darkModeToggle.isSelected() != dark) {
            darkModeToggle.setSelected(dark);
        }
    };

    @FXML
    private void initialize() {
        if (darkModeToggle != null) {
            darkModeToggle.setSelected(ThemeManager.isDarkMode());
            ThemeManager.addListener(themeListener);
            darkModeToggle.sceneProperty().addListener((obs, oldScene, newScene) -> {
                if (newScene == null) ThemeManager.removeListener(themeListener);
            });
        }
    }

    @FXML
    private void toggleDarkMode() {
        if (darkModeToggle != null) ThemeManager.setDarkMode(darkModeToggle.isSelected());
    }
}
