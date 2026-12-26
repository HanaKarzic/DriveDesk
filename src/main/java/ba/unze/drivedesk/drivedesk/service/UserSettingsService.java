package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.dao.MySQLUserSettingsDAO;
import ba.unze.drivedesk.drivedesk.dao.UserSettingsDAO;
import ba.unze.drivedesk.drivedesk.model.UserSettings;

import java.util.Optional;

public class UserSettingsService {

    private final UserSettingsDAO userSettingsDAO;

    public UserSettingsService() {
        this.userSettingsDAO = new MySQLUserSettingsDAO();
    }

    public UserSettingsService(UserSettingsDAO userSettingsDAO) {
        this.userSettingsDAO = userSettingsDAO;
    }

    public UserSettings loadSettings(int userId) {

        if (userId <= 0) {
            throw new IllegalArgumentException("Neispravan ID korisnika.");
        }

        Optional<UserSettings> existing =
                userSettingsDAO.findByUserId(userId);

        if (existing.isPresent()) {
            return existing.get();
        }

        UserSettings defaults = new UserSettings(
                userId,
                "bs",
                true,
                true,
                null
        );

        userSettingsDAO.insert(defaults);

        return defaults;
    }

    public void saveSettings(UserSettings settings) {

        if (settings == null) {
            throw new IllegalArgumentException("Postavke ne mogu biti null.");
        }

        if (settings.getUserId() <= 0) {
            throw new IllegalArgumentException("Neispravan ID korisnika.");
        }

        if (!"bs".equals(settings.getLanguage())
                && !"en".equals(settings.getLanguage())) {
            throw new IllegalArgumentException("Nepodržan jezik aplikacije.");
        }

        userSettingsDAO.update(settings);
    }
}