package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.database.DatabaseConnection;
import ba.unze.drivedesk.drivedesk.model.UserSettings;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;

public class MySQLUserSettingsDAO implements UserSettingsDAO {

    @Override
    public Optional<UserSettings> findByUserId(int userId) {

        String sql = """
                SELECT user_id, language, email_notifications,
                       lesson_reminders, updated_at
                FROM user_settings
                WHERE user_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    Timestamp timestamp = resultSet.getTimestamp("updated_at");

                    UserSettings settings = new UserSettings(
                            resultSet.getInt("user_id"),
                            resultSet.getString("language"),
                            resultSet.getBoolean("email_notifications"),
                            resultSet.getBoolean("lesson_reminders"),
                            timestamp != null ? timestamp.toLocalDateTime() : null
                    );

                    return Optional.of(settings);
                }
            }

            return Optional.empty();

        } catch (SQLException e) {
            throw new DAOException("Greška pri učitavanju korisničkih postavki.", e);
        }
    }

    @Override
    public void insert(UserSettings settings) {

        String sql = """
                INSERT INTO user_settings
                (user_id, language, email_notifications, lesson_reminders)
                VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, settings.getUserId());
            statement.setString(2, settings.getLanguage());
            statement.setBoolean(3, settings.isEmailNotifications());
            statement.setBoolean(4, settings.isLessonReminders());

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new DAOException("Greška pri kreiranju korisničkih postavki.", e);
        }
    }

    @Override
    public void update(UserSettings settings) {

        String sql = """
                UPDATE user_settings
                SET language = ?,
                    email_notifications = ?,
                    lesson_reminders = ?
                WHERE user_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, settings.getLanguage());
            statement.setBoolean(2, settings.isEmailNotifications());
            statement.setBoolean(3, settings.isLessonReminders());
            statement.setInt(4, settings.getUserId());

            int affectedRows = statement.executeUpdate();

            if (affectedRows == 0) {
                throw new DAOException("Korisničke postavke nisu pronađene.");
            }

        } catch (SQLException e) {
            throw new DAOException("Greška pri ažuriranju korisničkih postavki.", e);
        }
    }
}