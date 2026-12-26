
package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.model.UserSettings;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import ba.unze.drivedesk.drivedesk.service.UserSettingsService;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;

public class SettingsController {

    @FXML private ComboBox<String> languageCombo;
    @FXML private CheckBox emailNotificationsCheck;
    @FXML private CheckBox examRemindersCheck;

    private final UserSettingsService settingsService =
            new UserSettingsService();

    private UserSettings currentSettings;
    private boolean loadingSettings = false;

    @FXML
    private void initialize() {
        loadSettings();
        configureSettingsListeners();
    }

    private void loadSettings() {
        User user = UserSession.getCurrentUser();

        if (user == null) {
            showError("Nije pronađen prijavljeni korisnik.");
            return;
        }

        try {
            loadingSettings = true;

            currentSettings = settingsService.loadSettings(
                    user.getUserId()
            );

            languageCombo.setValue(
                    "en".equals(currentSettings.getLanguage())
                            ? "English"
                            : "Bosanski"
            );

            emailNotificationsCheck.setSelected(
                    currentSettings.isEmailNotifications()
            );

            examRemindersCheck.setSelected(
                    currentSettings.isLessonReminders()
            );

        } catch (RuntimeException e) {
            e.printStackTrace();
            showError("Postavke nisu uspješno učitane.");
        } finally {
            loadingSettings = false;
        }
    }

    private void configureSettingsListeners() {

        languageCombo.setOnAction(event -> saveSettings());

        emailNotificationsCheck.setOnAction(
                event -> saveSettings()
        );

        examRemindersCheck.setOnAction(
                event -> saveSettings()
        );
    }

    private void saveSettings() {

        if (loadingSettings || currentSettings == null) {
            return;
        }

        String selectedLanguage = languageCombo.getValue();

        if (selectedLanguage == null) {
            return;
        }

        currentSettings.setLanguage(
                "English".equals(selectedLanguage) ? "en" : "bs"
        );

        currentSettings.setEmailNotifications(
                emailNotificationsCheck.isSelected()
        );

        currentSettings.setLessonReminders(
                examRemindersCheck.isSelected()
        );

        try {
            settingsService.saveSettings(currentSettings);

        } catch (RuntimeException e) {
            e.printStackTrace();
            showError("Postavke nisu uspješno sačuvane.");
            loadSettings();
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Greška");
        alert.setHeaderText("Postavke aplikacije");
        alert.setContentText(message);
        alert.showAndWait();
    }
}
