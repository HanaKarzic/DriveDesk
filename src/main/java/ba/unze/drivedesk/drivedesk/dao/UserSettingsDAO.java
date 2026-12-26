package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.model.UserSettings;

import java.util.Optional;

public interface UserSettingsDAO {

    Optional<UserSettings> findByUserId(int userId);

    void insert(UserSettings settings);

    void update(UserSettings settings);
}