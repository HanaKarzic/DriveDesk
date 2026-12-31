
package ba.unze.drivedesk.drivedesk.dao;
import ba.unze.drivedesk.drivedesk.database.DatabaseConnection;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.security.PasswordHasher;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MySQLInstructorDAO implements InstructorDAO {

    private static final String INSERT =
            "INSERT INTO instructors " +
                    "(user_id, first_name, last_name, phone, email) " +
                    "VALUES (?, ?, ?, ?, ?)";

    private static final String SELECT_DETAILS =
            "SELECT i.instructor_id, i.user_id, i.first_name, " +
                    "i.last_name, i.phone, i.email, " +
                    "u.is_active, " +

                    "(SELECT COUNT(*) FROM candidates c " +
                    "WHERE c.instructor_id = i.instructor_id) " +
                    "AS candidate_count, " +

                    "(SELECT COUNT(*) FROM lessons l " +
                    "WHERE l.instructor_id = i.instructor_id " +
                    "AND MONTH(l.lesson_date) = MONTH(CURRENT_DATE) " +
                    "AND YEAR(l.lesson_date) = YEAR(CURRENT_DATE)) " +
                    "AS lesson_count, " +

                    "(SELECT GROUP_CONCAT(DISTINCT cat.category_code " +
                    "ORDER BY cat.category_code SEPARATOR ', ') " +
                    "FROM candidates c " +
                    "JOIN candidate_categories cc " +
                    "ON c.candidate_id = cc.candidate_id " +
                    "JOIN categories cat " +
                    "ON cc.category_id = cat.category_id " +
                    "WHERE c.instructor_id = i.instructor_id) " +
                    "AS categories " +

                    "FROM instructors i " +
                    "JOIN users u ON i.user_id = u.user_id ";
    private static final String INSERT_USER =
            "INSERT INTO users (username, password_hash, role_id, is_active) " +
                    "VALUES (?, ?, (SELECT role_id FROM roles WHERE role_name = 'EMPLOYEE'), TRUE)";

    private static final String UPDATE_STATUS =
            "UPDATE users u " +
                    "JOIN instructors i ON i.user_id = u.user_id " +
                    "SET u.is_active = ? " +
                    "WHERE i.instructor_id = ?";
    private static final String SELECT_BY_ID =
            SELECT_DETAILS + "WHERE i.instructor_id = ?";

    private static final String SELECT_BY_USER_ID =
            SELECT_DETAILS + "WHERE i.user_id = ?";

    private static final String SELECT_ALL =
            SELECT_DETAILS + "ORDER BY i.instructor_id";

    private static final String UPDATE =
            "UPDATE instructors SET user_id = ?, first_name = ?, " +
                    "last_name = ?, phone = ?, email = ? " +
                    "WHERE instructor_id = ?";

    private static final String DELETE =
            "DELETE FROM instructors WHERE instructor_id = ?";

    @Override
    public int insert(Instructor instructor) {

        validateInstructor(instructor);

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     INSERT, Statement.RETURN_GENERATED_KEYS)) {

            setInstructorParameters(statement, instructor);

            int affectedRows = statement.executeUpdate();

            if (affectedRows == 0) {
                throw new DAOException("Dodavanje instruktora nije uspjelo.");
            }

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {

                if (generatedKeys.next()) {
                    int generatedId = generatedKeys.getInt(1);
                    instructor.setInstructorId(generatedId);
                    return generatedId;
                }

                throw new DAOException(
                        "Dodavanje instruktora nije vratilo generisani ID."
                );
            }

        } catch (SQLException e) {
            throw new DAOException(
                    "Greška prilikom dodavanja instruktora.", e
            );
        }
    }
    @Override
    public int createInstructorWithAccount(
            Instructor instructor,
            String username,
            String password
    ) {
        if (instructor == null) {
            throw new IllegalArgumentException("Instruktor ne smije biti null.");
        }

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Korisničko ime je obavezno.");
        }

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Lozinka je obavezna.");
        }

        if (instructor.getFirstName() == null
                || instructor.getFirstName().isBlank()
                || instructor.getLastName() == null
                || instructor.getLastName().isBlank()) {
            throw new IllegalArgumentException(
                    "Ime i prezime instruktora su obavezni."
            );
        }

        String passwordHash = PasswordHasher.hashPassword(password);

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                int userId;

                try (PreparedStatement userStatement =
                             connection.prepareStatement(
                                     INSERT_USER,
                                     Statement.RETURN_GENERATED_KEYS
                             )) {

                    userStatement.setString(1, username.trim());
                    userStatement.setString(2, passwordHash);

                    userStatement.executeUpdate();

                    try (ResultSet keys = userStatement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new DAOException(
                                    "Kreiranje korisničkog računa nije uspjelo."
                            );
                        }

                        userId = keys.getInt(1);
                    }
                }

                instructor.setUserId(userId);

                try (PreparedStatement instructorStatement =
                             connection.prepareStatement(
                                     INSERT,
                                     Statement.RETURN_GENERATED_KEYS
                             )) {

                    setInstructorParameters(instructorStatement, instructor);

                    instructorStatement.executeUpdate();

                    try (ResultSet keys =
                                 instructorStatement.getGeneratedKeys()) {

                        if (!keys.next()) {
                            throw new DAOException(
                                    "Kreiranje instruktora nije uspjelo."
                            );
                        }

                        int instructorId = keys.getInt(1);

                        connection.commit();

                        instructor.setInstructorId(instructorId);

                        return instructorId;
                    }
                }

            } catch (Exception e) {
                connection.rollback();

                if (e instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }

                throw new DAOException(
                        "Greška prilikom kreiranja instruktora.", e
                );
            }

        } catch (SQLException e) {

            if ("23000".equals(e.getSQLState())) {
                throw new DAOException(
                        "Korisničko ime već postoji ili podaci nisu ispravni.", e
                );
            }

            throw new DAOException(
                    "Greška prilikom kreiranja korisničkog računa i instruktora.",
                    e
            );
        }
    }

    @Override
    public boolean updateStatus(int instructorId, boolean active) {

        if (instructorId <= 0) {
            throw new IllegalArgumentException(
                    "ID instruktora mora biti veći od nule."
            );
        }

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(UPDATE_STATUS)) {

            statement.setBoolean(1, active);
            statement.setInt(2, instructorId);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new DAOException(
                    "Greška prilikom promjene statusa instruktora.", e
            );
        }
    }
    @Override
    public Optional<Instructor> findById(int instructorId) {

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_BY_ID)) {

            statement.setInt(1, instructorId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(InstructorMapper.map(resultSet));
                }

                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new DAOException(
                    "Greška prilikom pronalaska instruktora po ID-u.", e
            );
        }
    }

    @Override
    public Optional<Instructor> findByUserId(int userId) {

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_BY_USER_ID)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(InstructorMapper.map(resultSet));
                }

                return Optional.empty();
            }

        } catch (SQLException e) {
            throw new DAOException(
                    "Greška prilikom pronalaska instruktora po user ID-u.", e
            );
        }
    }

    @Override
    public List<Instructor> findAll() {

        List<Instructor> instructors = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(SELECT_ALL);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                instructors.add(InstructorMapper.map(resultSet));
            }

            return instructors;

        } catch (SQLException e) {
            throw new DAOException(
                    "Greška prilikom učitavanja instruktora.", e
            );
        }
    }
    @Override
    public List<Instructor> findFiltered(
            String searchText,
            String categoryCode,
            Boolean active,
            Boolean hasCandidates
    ) {

        List<Instructor> instructors = new ArrayList<>();
        List<Object> parameters = new ArrayList<>();

        StringBuilder sql = new StringBuilder(SELECT_DETAILS);
        sql.append("WHERE 1 = 1 ");

        if (searchText != null && !searchText.isBlank()) {

            String searchPattern =
                    "%" + searchText.trim().toLowerCase() + "%";

            sql.append(
                    "AND (" +
                            "LOWER(i.first_name) LIKE ? " +
                            "OR LOWER(i.last_name) LIKE ? " +
                            "OR LOWER(CONCAT(i.first_name, ' ', i.last_name)) LIKE ? " +
                            "OR LOWER(COALESCE(i.phone, '')) LIKE ? " +
                            "OR LOWER(COALESCE(i.email, '')) LIKE ?" +
                            ") "
            );

            for (int i = 0; i < 5; i++) {
                parameters.add(searchPattern);
            }
        }

        if (categoryCode != null
                && !categoryCode.isBlank()
                && !categoryCode.equalsIgnoreCase("Sve")) {

            sql.append(
                    "AND EXISTS (" +
                            "SELECT 1 " +
                            "FROM candidates c " +
                            "JOIN candidate_categories cc " +
                            "ON c.candidate_id = cc.candidate_id " +
                            "JOIN categories cat " +
                            "ON cc.category_id = cat.category_id " +
                            "WHERE c.instructor_id = i.instructor_id " +
                            "AND cat.category_code = ?" +
                            ") "
            );

            parameters.add(categoryCode.trim().toUpperCase());
        }

        if (active != null) {
            sql.append("AND u.is_active = ? ");
            parameters.add(active);
        }

        if (hasCandidates != null) {

            if (hasCandidates) {
                sql.append(
                        "AND EXISTS (" +
                                "SELECT 1 FROM candidates c " +
                                "WHERE c.instructor_id = i.instructor_id" +
                                ") "
                );
            } else {
                sql.append(
                        "AND NOT EXISTS (" +
                                "SELECT 1 FROM candidates c " +
                                "WHERE c.instructor_id = i.instructor_id" +
                                ") "
                );
            }
        }

        sql.append("ORDER BY i.instructor_id");

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql.toString())) {

            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    instructors.add(InstructorMapper.map(resultSet));
                }
            }

            return instructors;

        } catch (SQLException e) {
            throw new DAOException(
                    "Greška prilikom filtriranja instruktora.", e
            );
        }
    }
    @Override
    public boolean update(Instructor instructor) {

        validateInstructor(instructor);

        if (instructor.getInstructorId() <= 0) {
            throw new IllegalArgumentException(
                    "ID instruktora mora biti veći od nule."
            );
        }

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(UPDATE)) {

            setInstructorParameters(statement, instructor);
            statement.setInt(6, instructor.getInstructorId());

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {
            throw new DAOException(
                    "Greška prilikom izmjene instruktora.", e
            );
        }
    }

    @Override
    public boolean deleteById(int instructorId) {

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(DELETE)) {

            statement.setInt(1, instructorId);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {

            if ("23000".equals(e.getSQLState())) {
                throw new DAOException(
                        "Instruktor se ne može obrisati jer postoje " +
                                "povezani zapisi u bazi.", e
                );
            }

            throw new DAOException(
                    "Greška prilikom brisanja instruktora.", e
            );
        }
    }

    private void setInstructorParameters(
            PreparedStatement statement,
            Instructor instructor
    ) throws SQLException {

        statement.setInt(1, instructor.getUserId());
        statement.setString(2, instructor.getFirstName());
        statement.setString(3, instructor.getLastName());
        statement.setString(4, instructor.getPhone());
        statement.setString(5, instructor.getEmail());
    }

    private void validateInstructor(Instructor instructor) {

        if (instructor == null) {
            throw new IllegalArgumentException(
                    "Instruktor ne smije biti null."
            );
        }

        if (instructor.getUserId() <= 0) {
            throw new IllegalArgumentException(
                    "User ID mora biti veći od nule."
            );
        }

        if (instructor.getFirstName() == null ||
                instructor.getFirstName().isBlank()) {
            throw new IllegalArgumentException(
                    "Ime instruktora je obavezno."
            );
        }

        if (instructor.getLastName() == null ||
                instructor.getLastName().isBlank()) {
            throw new IllegalArgumentException(
                    "Prezime instruktora je obavezno."
            );
        }
    }
}
