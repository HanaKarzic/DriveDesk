
package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.database.DatabaseConnection;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.TrainingStatus;
import ba.unze.drivedesk.drivedesk.model.CandidateCategoryInfo;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MySQLCandidateDAO implements CandidateDAO {

    private static final String INSERT_SQL = """
        INSERT INTO candidates (
            instructor_id,
            first_name,
            last_name,
            jmbg,
            date_of_birth,
            address,
            phone,
            email,
            training_status,
            total_price,
            contract_number,
            theory_status,
            driving_status
        )
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;

    private static final String SELECT_BY_ID_SQL = """
            SELECT *
            FROM candidates
            WHERE candidate_id = ?
            """;

    private static final String SELECT_BY_JMBG_SQL = """
            SELECT *
            FROM candidates
            WHERE jmbg = ?
            """;

    private static final String SELECT_ALL_SQL = """
            SELECT *
            FROM candidates
            ORDER BY last_name, first_name
            """;
    private static final String SELECT_ALL_CANDIDATE_CATEGORIES_SQL = """
        SELECT
            cc.candidate_id,
            cc.category_id,
            c.category_code,
            cc.enrollment_date,
            cc.status
        FROM candidate_categories cc
        JOIN categories c
            ON cc.category_id = c.category_id
        ORDER BY cc.candidate_id, c.category_code
        """;
    @Override
    public List<CandidateCategoryInfo> findAllCandidateCategories() {

        List<CandidateCategoryInfo> categoryInfoList = new ArrayList<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     SELECT_ALL_CANDIDATE_CATEGORIES_SQL);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {

                Date enrollmentDate = resultSet.getDate("enrollment_date");

                CandidateCategoryInfo categoryInfo = new CandidateCategoryInfo(
                        resultSet.getInt("candidate_id"),
                        resultSet.getInt("category_id"),
                        resultSet.getString("category_code"),
                        enrollmentDate != null ? enrollmentDate.toLocalDate() : null,
                        TrainingStatus.valueOf(resultSet.getString("status"))
                );

                categoryInfoList.add(categoryInfo);
            }

            return categoryInfoList;

        } catch (SQLException e) {

            throw new DAOException(
                    "Greška prilikom učitavanja kategorija kandidata.",
                    e
            );
        }
    }
    private static final String UPDATE_SQL = """
        UPDATE candidates
        SET instructor_id = ?,
            first_name = ?,
            last_name = ?,
            jmbg = ?,
            date_of_birth = ?,
            address = ?,
            phone = ?,
            email = ?,
            training_status = ?,
            total_price = ?,
            contract_number = ?,
            theory_status = ?,
            driving_status = ?
        WHERE candidate_id = ?
        """;

    private static final String SELECT_BY_INSTRUCTOR_SQL = """
            SELECT *
            FROM candidates
            WHERE instructor_id = ?
            ORDER BY last_name, first_name
            """;

    private static final String UPSERT_CANDIDATE_CATEGORY_SQL = """
            INSERT INTO candidate_categories (candidate_id, category_id, enrollment_date, status)
            VALUES (?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                enrollment_date = VALUES(enrollment_date),
                status = VALUES(status)
            """;

    private static final String DELETE_SQL = """
            DELETE FROM candidates
            WHERE candidate_id = ?
            """;


    @Override
    public int insert(Candidate candidate) {

        validateCandidate(candidate);

        String sql = INSERT_SQL;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(
                             sql,
                             Statement.RETURN_GENERATED_KEYS
                     )) {

            setCandidateParameters(statement, candidate);

            statement.executeUpdate();

            try (ResultSet generatedKeys =
                         statement.getGeneratedKeys()) {

                if (generatedKeys.next()) {

                    int candidateId = generatedKeys.getInt(1);

                    candidate.setCandidateId(candidateId);

                    return candidateId;
                }

                throw new DAOException(
                        "Kandidat je dodan, ali ID nije vraćen."
                );
            }

        } catch (SQLException e) {

            throw new DAOException(
                    "Greška prilikom dodavanja kandidata.",
                    e
            );
        }
    }


    @Override
    public Optional<Candidate> findById(int candidateId) {

        String sql = SELECT_BY_ID_SQL;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, candidateId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(
                            CandidateMapper.map(resultSet)
                    );
                }

                return Optional.empty();
            }

        } catch (SQLException e) {

            throw new DAOException(
                    "Greška prilikom pronalaženja kandidata.",
                    e
            );
        }
    }


    @Override
    public Optional<Candidate> findByJmbg(String jmbg) {

        String sql = SELECT_BY_JMBG_SQL;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, jmbg);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(
                            CandidateMapper.map(resultSet)
                    );
                }

                return Optional.empty();
            }

        } catch (SQLException e) {

            throw new DAOException(
                    "Greška prilikom pronalaženja kandidata po JMBG-u.",
                    e
            );
        }
    }


    @Override
    public List<Candidate> findAll() {

        List<Candidate> candidates = new ArrayList<>();

        String sql = SELECT_ALL_SQL;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql);

             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {

                candidates.add(
                        CandidateMapper.map(resultSet)
                );
            }

            return candidates;

        } catch (SQLException e) {

            throw new DAOException(
                    "Greška prilikom učitavanja kandidata.",
                    e
            );
        }
    }

    @Override
    public List<Candidate> findByInstructorId(int instructorId) {
        List<Candidate> candidates = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_INSTRUCTOR_SQL)) {
            statement.setInt(1, instructorId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    candidates.add(CandidateMapper.map(resultSet));
                }
            }
            return candidates;
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom učitavanja kandidata za instruktora.", e);
        }
    }

    @Override
    public List<String> findCategoryCodesByCandidateId(int candidateId) {
        String sql = """
                SELECT category.category_code
                FROM candidate_categories assigned
                JOIN categories category ON category.category_id = assigned.category_id
                WHERE assigned.candidate_id = ?
                ORDER BY category.category_code
                """;
        List<String> categoryCodes = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, candidateId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    String code = resultSet.getString(1);
                    if (code != null && !code.isBlank()) categoryCodes.add(code.trim());
                }
            }
            return categoryCodes;
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom učitavanja kategorije kandidata.", e);
        }
    }

    @Override
    public void saveCandidateCategory(int candidateId, int categoryId, LocalDate enrollmentDate, TrainingStatus status) {
        if (candidateId <= 0 || categoryId <= 0) {
            return;
        }
        LocalDate effectiveDate = enrollmentDate != null ? enrollmentDate : LocalDate.now();
        TrainingStatus effectiveStatus = status != null ? status : TrainingStatus.ACTIVE;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPSERT_CANDIDATE_CATEGORY_SQL)) {
            statement.setInt(1, candidateId);
            statement.setInt(2, categoryId);
            statement.setDate(3, Date.valueOf(effectiveDate));
            statement.setString(4, effectiveStatus.name());
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom povezivanja kategorije kandidata.", e);
        }
    }


    @Override
    public boolean update(Candidate candidate) {

        validateCandidate(candidate);

        if (candidate.getCandidateId() <= 0) {
            throw new IllegalArgumentException(
                    "ID kandidata nije ispravan."
            );
        }

        String sql = UPDATE_SQL;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            setCandidateParameters(statement, candidate);

            statement.setInt(
                    14,
                    candidate.getCandidateId()
            );

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {

            throw new DAOException(
                    "Greška prilikom izmjene kandidata.",
                    e
            );
        }
    }


    @Override
    public boolean deleteById(int candidateId) {

        if (candidateId <= 0) {
            throw new IllegalArgumentException(
                    "ID kandidata nije ispravan."
            );
        }

        String sql = DELETE_SQL;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, candidateId);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {

            if ("23000".equals(e.getSQLState())) {

                throw new DAOException(
                        "Kandidat se ne može obrisati jer postoje "
                                + "povezani zapisi u drugim tabelama.",
                        e
                );
            }

            throw new DAOException(
                    "Greška prilikom brisanja kandidata.",
                    e
            );
        }
    }


    private void setCandidateParameters(
            PreparedStatement statement,
            Candidate candidate
    ) throws SQLException {

        statement.setInt(
                1,
                candidate.getInstructorId()
        );

        statement.setString(
                2,
                candidate.getFirstName()
        );

        statement.setString(
                3,
                candidate.getLastName()
        );

        statement.setString(
                4,
                candidate.getJmbg()
        );

        if (candidate.getDateOfBirth() != null) {

            statement.setDate(
                    5,
                    Date.valueOf(candidate.getDateOfBirth())
            );

        } else {

            statement.setNull(5, Types.DATE);
        }

        statement.setString(
                6,
                candidate.getAddress()
        );

        statement.setString(
                7,
                candidate.getPhone()
        );

        statement.setString(
                8,
                candidate.getEmail()
        );

        TrainingStatus status = candidate.getTrainingStatus() == null
                ? TrainingStatus.ACTIVE
                : candidate.getTrainingStatus();

        candidate.setTrainingStatus(status);

        statement.setString(
                9,
                status.name()
        );

        BigDecimal totalPrice = candidate.getTotalPrice() == null
                ? BigDecimal.ZERO
                : candidate.getTotalPrice();

        candidate.setTotalPrice(totalPrice);

        statement.setBigDecimal(
                10,
                totalPrice
        );
        statement.setString(
                11,
                candidate.getContractNumber()
        );

        statement.setString(
                12,
                candidate.getTheoryStatus() == null
                        ? null
                        : candidate.getTheoryStatus().name()
        );

        statement.setString(
                13,
                candidate.getDrivingStatus() == null
                        ? null
                        : candidate.getDrivingStatus().name()
        );
    }


    private void validateCandidate(Candidate candidate) {

        if (candidate == null) {
            throw new IllegalArgumentException(
                    "Kandidat ne smije biti null."
            );
        }

        if (candidate.getInstructorId() <= 0) {
            throw new IllegalArgumentException(
                    "Kandidat mora imati ispravnog instruktora."
            );
        }

        if (candidate.getFirstName() == null
                || candidate.getFirstName().isBlank()) {

            throw new IllegalArgumentException(
                    "Ime kandidata je obavezno."
            );
        }

        if (candidate.getLastName() == null
                || candidate.getLastName().isBlank()) {

            throw new IllegalArgumentException(
                    "Prezime kandidata je obavezno."
            );
        }

        if (candidate.getJmbg() == null
                || candidate.getJmbg().isBlank()) {

            throw new IllegalArgumentException(
                    "JMBG kandidata je obavezan."
            );
        }
    }
    @Override
    public boolean setArchived(
            int candidateId,
            boolean archived
    ) {

        if (candidateId <= 0) {
            throw new IllegalArgumentException(
                    "ID kandidata nije ispravan."
            );
        }

        String sql = """
            UPDATE candidates
            SET is_archived = ?
            WHERE candidate_id = ?
              AND (
                  ? = FALSE
                  OR training_status IN ('COMPLETED', 'DROPPED')
              )
            """;

        try (Connection connection =
                     DatabaseConnection.getConnection();

             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setBoolean(1, archived);
            statement.setInt(2, candidateId);
            statement.setBoolean(3, archived);

            return statement.executeUpdate() > 0;

        } catch (SQLException e) {

            throw new DAOException(
                    "Greška prilikom promjene arhiviranosti kandidata.",
                    e
            );
        }
    }
    @Override
    public int saveWithCategory(
            Candidate candidate,
            Integer originalCategoryId,
            int categoryId,
            LocalDate enrollmentDate,
            TrainingStatus categoryStatus
    ) {

        validateCandidate(candidate);

        if (categoryId <= 0
                || enrollmentDate == null
                || categoryStatus == null) {

            throw new IllegalArgumentException(
                    "Podaci o kategoriji nisu potpuni."
            );
        }

        try (Connection connection =
                     DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {

                int candidateId = candidate.getCandidateId();

                if (candidateId <= 0) {

                    try (PreparedStatement statement =
                                 connection.prepareStatement(
                                         INSERT_SQL,
                                         Statement.RETURN_GENERATED_KEYS
                                 )) {

                        setCandidateParameters(statement, candidate);

                        statement.executeUpdate();

                        try (ResultSet keys =
                                     statement.getGeneratedKeys()) {

                            if (!keys.next()) {
                                throw new DAOException(
                                        "ID kandidata nije vraćen."
                                );
                            }

                            candidateId = keys.getInt(1);
                        }
                    }

                } else {

                    // Provjera da kandidat postoji i nije arhiviran.
                    String checkSql = """
                        SELECT is_archived
                        FROM candidates
                        WHERE candidate_id = ?
                        FOR UPDATE
                        """;

                    try (PreparedStatement statement =
                                 connection.prepareStatement(checkSql)) {

                        statement.setInt(1, candidateId);

                        try (ResultSet rs = statement.executeQuery()) {

                            if (!rs.next() || rs.getBoolean("is_archived")) {

                                throw new DAOException(
                                        "Kandidat ne postoji "
                                                + "ili je arhiviran."
                                );
                            }
                        }
                    }

                    try (PreparedStatement statement =
                                 connection.prepareStatement(UPDATE_SQL)) {

                        setCandidateParameters(statement, candidate);

                        statement.setInt(14, candidateId);

                        statement.executeUpdate();
                    }
                }

                saveCategoryInTransaction(
                        connection,
                        candidateId,
                        originalCategoryId,
                        categoryId,
                        enrollmentDate,
                        categoryStatus
                );

                connection.commit();

                candidate.setCandidateId(candidateId);

                return candidateId;

            } catch (SQLException | RuntimeException e) {

                connection.rollback();

                throw e;
            }

        } catch (SQLException e) {

            throw new DAOException(
                    "Greška prilikom čuvanja kandidata i kategorije.",
                    e
            );
        }
    }
    private void saveCategoryInTransaction(
            Connection connection,
            int candidateId,
            Integer originalCategoryId,
            int categoryId,
            LocalDate enrollmentDate,
            TrainingStatus status
    ) throws SQLException {

        if (originalCategoryId == null
                || originalCategoryId == categoryId) {

            String sql = originalCategoryId == null
                    ? """
                  INSERT INTO candidate_categories
                      (candidate_id, category_id, enrollment_date, status)
                  VALUES (?, ?, ?, ?)
                  """
                    : UPSERT_CANDIDATE_CATEGORY_SQL;

            try (PreparedStatement statement =
                         connection.prepareStatement(sql)) {

                statement.setInt(1, candidateId);
                statement.setInt(2, categoryId);
                statement.setDate(3, Date.valueOf(enrollmentDate));
                statement.setString(4, status.name());

                statement.executeUpdate();
            }

            return;
        }


        String sql = """
            UPDATE candidate_categories cc
            SET category_id = ?,
                enrollment_date = ?,
                status = ?
            WHERE cc.candidate_id = ?
              AND cc.category_id = ?
              AND NOT EXISTS (
                  SELECT 1
                  FROM lessons l
                  WHERE l.candidate_id = cc.candidate_id
                    AND l.category_id = cc.category_id
              )
              AND NOT EXISTS (
                  SELECT 1
                  FROM exams e
                  WHERE e.candidate_id = cc.candidate_id
                    AND e.category_id = cc.category_id
              )
            """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, categoryId);
            statement.setDate(2, Date.valueOf(enrollmentDate));
            statement.setString(3, status.name());
            statement.setInt(4, candidateId);
            statement.setInt(5, originalCategoryId);

            if (statement.executeUpdate() == 0) {

                throw new DAOException(
                        "Nije moguće promijeniti postojeću kategoriju "
                                + "jer postoje povezani časovi, ispiti "
                                + "ili upis više ne postoji. "
                                + "Možete dodati novu kategoriju."
                );
            }
        }
    }
}
