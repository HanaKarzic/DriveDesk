package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.database.DatabaseConnection;
import ba.unze.drivedesk.drivedesk.model.User;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MySQLUserDAO implements UserDAO {

    private static final String SELECT_USERS_SQL = """
            SELECT
                u.user_id,
                u.username,
                u.password_hash,
                u.is_active,
                r.role_name,
                i.instructor_id,
                i.first_name,
                i.last_name,
                i.phone,
                i.email
            FROM users u
            INNER JOIN roles r ON u.role_id = r.role_id
            LEFT JOIN instructors i ON i.user_id = u.user_id
            """;

    private static final String FIND_BY_USERNAME_SQL =
            SELECT_USERS_SQL + " WHERE u.username = ?";

    @Override
    public Optional<User> findByUsername(String username) {

        if (username == null || username.isBlank()) {
            return Optional.empty();
        }

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(FIND_BY_USERNAME_SQL)) {

            statement.setString(1, username.trim());

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapUser(resultSet));
                }

                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new DAOException(
                    "Greška prilikom pronalaska korisnika: " + e.getMessage(), e
            );
        }
    }
    @Override
    public List<User> findAll() {
        String sql = SELECT_USERS_SQL + " ORDER BY u.user_id";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            List<User> users = new ArrayList<>();

            while (resultSet.next()) {
                users.add(mapUser(resultSet));
            }

            return users;

        } catch (SQLException e) {
            throw new DAOException(
                    "Greška prilikom učitavanja korisnika: " + e.getMessage(), e
            );
        }
    }

    @Override
    public List<User> findFiltered(
            String searchText,
            String roleName,
            Boolean active
    ) {
        StringBuilder sql = new StringBuilder(SELECT_USERS_SQL);
        sql.append(" WHERE 1 = 1 ");

        List<Object> parameters = new ArrayList<>();

        if (searchText != null && !searchText.isBlank()) {
            sql.append("""
                     AND (
                        u.username LIKE ?
                        OR i.first_name LIKE ?
                        OR i.last_name LIKE ?
                        OR i.email LIKE ?
                     )
                    """);

            String searchPattern = "%" + searchText.trim() + "%";

            parameters.add(searchPattern);
            parameters.add(searchPattern);
            parameters.add(searchPattern);
            parameters.add(searchPattern);
        }

        if (roleName != null && !roleName.isBlank()
                && !roleName.equalsIgnoreCase("SVE ULOGE")) {
            sql.append(" AND r.role_name = ? ");
            parameters.add(roleName.trim().toUpperCase());
        }

        if (active != null) {
            sql.append(" AND u.is_active = ? ");
            parameters.add(active);
        }

        sql.append(" ORDER BY u.user_id");

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql.toString())) {

            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }

            List<User> users = new ArrayList<>();

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    users.add(mapUser(resultSet));
                }
            }

            return users;

        } catch (SQLException e) {
            throw new DAOException(
                    "Greška prilikom filtriranja korisnika: " + e.getMessage(), e
            );
        }
    }

    @Override
    public void insert(User user) {
        validateUser(user, true);

        String sql = """
                INSERT INTO users (username, password_hash, role_id, is_active)
                VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                int roleId = findRoleId(connection, user.getRoleName());

                int userId;

                try (PreparedStatement statement = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS)) {

                    statement.setString(1, user.getUsername().trim());
                    statement.setString(2, user.getPasswordHash());
                    statement.setInt(3, roleId);
                    statement.setBoolean(4, user.isActive());

                    statement.executeUpdate();

                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException(
                                    "Nije moguće dobiti ID novog korisnika."
                            );
                        }
                        userId = keys.getInt(1);
                    }
                }

                if ("EMPLOYEE".equalsIgnoreCase(user.getRoleName())) {
                    insertInstructor(connection, userId, user);
                }

                connection.commit();
                user.setUserId(userId);

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new DAOException(
                    "Greška prilikom dodavanja korisnika: " + e.getMessage(), e
            );
        }
    }

    @Override
    public void update(User user) {
        validateUser(user, false);

        String sql = """
                UPDATE users
                SET username = ?, role_id = ?, is_active = ?
                WHERE user_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try {
                int roleId = findRoleId(connection, user.getRoleName());

                if ("ADMIN".equalsIgnoreCase(user.getRoleName())
                        && instructorExists(connection, user.getUserId())) {
                    throw new SQLException(
                            "Nije moguće promijeniti ulogu instruktora u administratora "
                                    + "dok je račun povezan s profilom instruktora."
                    );
                }

                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, user.getUsername().trim());
                    statement.setInt(2, roleId);
                    statement.setBoolean(3, user.isActive());
                    statement.setInt(4, user.getUserId());

                    if (statement.executeUpdate() == 0) {
                        throw new SQLException("Korisnik nije pronađen.");
                    }
                }

                if ("EMPLOYEE".equalsIgnoreCase(user.getRoleName())) {
                    saveInstructor(connection, user);
                }

                connection.commit();

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new DAOException(
                    "Greška prilikom uređivanja korisnika: " + e.getMessage(), e
            );
        }
    }

    @Override
    public void deleteById(int userId) {
        String sql = "DELETE FROM users WHERE user_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);

            if (statement.executeUpdate() == 0) {
                throw new DAOException("Korisnik nije pronađen.");
            }

        } catch (SQLException e) {
            throw new DAOException(
                    "Korisnik se ne može obrisati jer postoje povezani podaci "
                            + "ili je došlo do greške u bazi: " + e.getMessage(),
                    e
            );
        }
    }

    private User mapUser(ResultSet resultSet) throws SQLException {
        User user = new User(
                resultSet.getInt("user_id"),
                resultSet.getString("username"),
                resultSet.getString("password_hash"),
                resultSet.getString("role_name"),
                resultSet.getBoolean("is_active")
        );

        int instructorId = resultSet.getInt("instructor_id");

        if (!resultSet.wasNull()) {
            user.setInstructorId(instructorId);
            user.setFirstName(resultSet.getString("first_name"));
            user.setLastName(resultSet.getString("last_name"));
            user.setPhone(resultSet.getString("phone"));
            user.setEmail(resultSet.getString("email"));
        }

        return user;
    }

    private int findRoleId(Connection connection, String roleName)
            throws SQLException {

        String sql = "SELECT role_id FROM roles WHERE role_name = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, roleName.trim().toUpperCase());

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new SQLException("Nepoznata korisnička uloga: " + roleName);
                }
                return resultSet.getInt("role_id");
            }
        }
    }

    private void insertInstructor(
            Connection connection,
            int userId,
            User user
    ) throws SQLException {

        String sql = """
                INSERT INTO instructors
                    (user_id, first_name, last_name, phone, email)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, user.getFirstName().trim());
            statement.setString(3, user.getLastName().trim());
            statement.setString(4, user.getPhone());
            statement.setString(5, user.getEmail());
            statement.executeUpdate();
        }
    }

    private void saveInstructor(Connection connection, User user)
            throws SQLException {

        if (instructorExists(connection, user.getUserId())) {
            String sql = """
                    UPDATE instructors
                    SET first_name = ?, last_name = ?, phone = ?, email = ?
                    WHERE user_id = ?
                    """;

            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, user.getFirstName().trim());
                statement.setString(2, user.getLastName().trim());
                statement.setString(3, user.getPhone());
                statement.setString(4, user.getEmail());
                statement.setInt(5, user.getUserId());
                statement.executeUpdate();
            }
        } else {
            insertInstructor(connection, user.getUserId(), user);
        }
    }

    private boolean instructorExists(Connection connection, int userId)
            throws SQLException {

        String sql = "SELECT 1 FROM instructors WHERE user_id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private void validateUser(User user, boolean newUser) {
        if (user == null) {
            throw new IllegalArgumentException("Korisnik nije proslijeđen.");
        }

        if (user.getUsername() == null || user.getUsername().isBlank()) {
            throw new IllegalArgumentException("Korisničko ime je obavezno.");
        }

        if (user.getRoleName() == null || user.getRoleName().isBlank()) {
            throw new IllegalArgumentException("Uloga korisnika je obavezna.");
        }

        if (newUser && (user.getPasswordHash() == null
                || user.getPasswordHash().isBlank())) {
            throw new IllegalArgumentException("Hash lozinke je obavezan.");
        }

        if ("EMPLOYEE".equalsIgnoreCase(user.getRoleName())) {
            if (user.getFirstName() == null || user.getFirstName().isBlank()
                    || user.getLastName() == null || user.getLastName().isBlank()) {
                throw new IllegalArgumentException(
                        "Ime i prezime instruktora su obavezni."
                );
            }
        }

        if (!"ADMIN".equalsIgnoreCase(user.getRoleName())
                && !"EMPLOYEE".equalsIgnoreCase(user.getRoleName())) {
            throw new IllegalArgumentException("Nepoznata korisnička uloga.");
        }
    }
    @Override
    public void updatePasswordHash(int userId, String passwordHash) {

        if (userId <= 0) {
            throw new IllegalArgumentException("Neispravan ID korisnika.");
        }

        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Hash lozinke je obavezan.");
        }

        String sql = """
            UPDATE users
            SET password_hash = ?
            WHERE user_id = ?
            """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, passwordHash);
            statement.setInt(2, userId);

            if (statement.executeUpdate() == 0) {
                throw new DAOException("Korisnik nije pronađen.");
            }

        } catch (SQLException e) {
            throw new DAOException(
                    "Greška prilikom promjene lozinke: " + e.getMessage(), e
            );
        }
    }
}