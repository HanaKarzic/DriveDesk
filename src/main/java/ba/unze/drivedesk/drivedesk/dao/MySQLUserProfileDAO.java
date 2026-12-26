
package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.database.DatabaseConnection;
import ba.unze.drivedesk.drivedesk.model.UserProfile;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class MySQLUserProfileDAO implements UserProfileDAO {

    private static final String FIND_BY_USER_ID_SQL = """
            SELECT
                user_id,
                first_name,
                last_name,
                email,
                phone,
                profile_image_path
            FROM user_profiles
            WHERE user_id = ?
            """;

    private static final String SAVE_SQL = """
            INSERT INTO user_profiles (
                user_id,
                first_name,
                last_name,
                email,
                phone,
                profile_image_path
            )
            VALUES (?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                first_name = VALUES(first_name),
                last_name = VALUES(last_name),
                email = VALUES(email),
                phone = VALUES(phone),
                profile_image_path = VALUES(profile_image_path)
            """;

    @Override
    public Optional<UserProfile> findByUserId(int userId) {

        if (userId <= 0) {
            throw new IllegalArgumentException(
                    "ID korisnika mora biti veći od nule."
            );
        }

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(FIND_BY_USER_ID_SQL)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {

                    UserProfile profile = new UserProfile(
                            resultSet.getInt("user_id"),
                            resultSet.getString("first_name"),
                            resultSet.getString("last_name"),
                            resultSet.getString("email"),
                            resultSet.getString("phone"),
                            resultSet.getString("profile_image_path")
                    );

                    return Optional.of(profile);
                }

                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new DAOException(
                    "Greška prilikom učitavanja korisničkog profila: "
                            + e.getMessage(),
                    e
            );
        }
    }

    @Override
    public void save(UserProfile profile) {

        if (profile == null) {
            throw new IllegalArgumentException(
                    "Korisnički profil nije proslijeđen."
            );
        }

        if (profile.getUserId() <= 0) {
            throw new IllegalArgumentException(
                    "ID korisnika mora biti veći od nule."
            );
        }

        if (profile.getFirstName() == null
                || profile.getFirstName().isBlank()) {
            throw new IllegalArgumentException(
                    "Ime je obavezno."
            );
        }

        if (profile.getLastName() == null
                || profile.getLastName().isBlank()) {
            throw new IllegalArgumentException(
                    "Prezime je obavezno."
            );
        }

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SAVE_SQL)) {

            statement.setInt(1, profile.getUserId());
            statement.setString(2, profile.getFirstName().trim());
            statement.setString(3, profile.getLastName().trim());

            statement.setString(
                    4,
                    normalize(profile.getEmail())
            );

            statement.setString(
                    5,
                    normalize(profile.getPhone())
            );

            statement.setString(
                    6,
                    normalize(profile.getProfileImagePath())
            );

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new DAOException(
                    "Greška prilikom čuvanja korisničkog profila: "
                            + e.getMessage(),
                    e
            );
        }
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
