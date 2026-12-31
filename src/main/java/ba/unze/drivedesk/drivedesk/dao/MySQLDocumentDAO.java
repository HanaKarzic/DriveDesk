package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.database.DatabaseConnection;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentItem;
import ba.unze.drivedesk.drivedesk.model.CandidateDocumentSummary;
import ba.unze.drivedesk.drivedesk.model.Document;
import ba.unze.drivedesk.drivedesk.model.DocumentCategory;
import ba.unze.drivedesk.drivedesk.model.DocumentVisibility;
import ba.unze.drivedesk.drivedesk.service.CandidateDocumentRequirements;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class MySQLDocumentDAO implements DocumentDAO {

    private static volatile boolean schemaReady = false;

    private static final String CREATE_DOCUMENTS_TABLE_SQL = """
            CREATE TABLE IF NOT EXISTS documents (
                document_id INT AUTO_INCREMENT PRIMARY KEY,
                title VARCHAR(150) NOT NULL,
                description VARCHAR(500),
                category VARCHAR(50) NOT NULL DEFAULT 'OSTALO',
                visibility ENUM('ALL_INSTRUCTORS', 'ADMIN_ONLY')
                    NOT NULL DEFAULT 'ALL_INSTRUCTORS',
                file_name VARCHAR(255) NOT NULL,
                mime_type VARCHAR(120) NOT NULL DEFAULT 'application/pdf',
                file_size BIGINT NOT NULL DEFAULT 0,
                file_extension VARCHAR(16) NOT NULL DEFAULT 'pdf',
                storage_path VARCHAR(500),
                file_data LONGBLOB,
                candidate_id INT NULL,
                instructor_id INT NULL,
                source VARCHAR(30) NOT NULL DEFAULT 'MANUAL',
                uploaded_by_user_id INT NULL,
                uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                CONSTRAINT fk_documents_candidate FOREIGN KEY (candidate_id)
                    REFERENCES candidates(candidate_id) ON UPDATE CASCADE ON DELETE SET NULL,
                CONSTRAINT fk_documents_uploaded_by FOREIGN KEY (uploaded_by_user_id)
                    REFERENCES users(user_id) ON UPDATE CASCADE ON DELETE SET NULL
            ) ENGINE=InnoDB
            """;

    private static final String CREATE_PROCESSED_EMAILS_SQL = """
            CREATE TABLE IF NOT EXISTS processed_emails (
                processed_email_id INT AUTO_INCREMENT PRIMARY KEY,
                message_uid VARCHAR(255) NOT NULL UNIQUE,
                sender_email VARCHAR(160),
                subject VARCHAR(255),
                documents_saved INT NOT NULL DEFAULT 0,
                processed_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
            ) ENGINE=InnoDB
            """;

    private static final String SELECT_BASE_SQL = """
            SELECT
                d.document_id,
                d.title,
                d.description,
                d.category,
                d.visibility,
                d.file_name,
                d.mime_type,
                d.file_size,
                d.file_extension,
                d.storage_path,
                d.candidate_id,
                CONCAT(c.first_name, ' ', c.last_name) AS candidate_name,
                d.instructor_id,
                d.source,
                d.uploaded_by_user_id,
                u.username AS uploaded_by_name,
                d.uploaded_at,
                d.updated_at
            FROM documents d
            LEFT JOIN candidates c ON c.candidate_id = d.candidate_id
            LEFT JOIN users u ON u.user_id = d.uploaded_by_user_id
            """;

    private static final String FIND_ALL_SQL = SELECT_BASE_SQL + """
            ORDER BY d.updated_at DESC, d.document_id DESC
            """;

    private static final String FIND_INSTRUCTOR_ACCESSIBLE_SQL = SELECT_BASE_SQL + """
            WHERE d.visibility = 'ALL_INSTRUCTORS'
            ORDER BY d.updated_at DESC, d.document_id DESC
            """;

    private static final String FIND_BY_ID_SQL = SELECT_BASE_SQL + """
            WHERE d.document_id = ?
            """;

    private static final String EXISTS_BY_TITLE_SQL = """
            SELECT 1 FROM documents WHERE title = ? LIMIT 1
            """;

    private static final String FIND_BY_CANDIDATE_CAT_SQL = SELECT_BASE_SQL + """
            WHERE d.candidate_id = ? AND d.category = ?
            ORDER BY d.uploaded_at DESC, d.document_id DESC
            LIMIT 1
            """;

    private static final String FIND_BYTES_SQL = """
            SELECT file_data FROM documents WHERE document_id = ?
            """;

    private static final String INSERT_SQL = """
            INSERT INTO documents (
                title, description, category, visibility,
                file_name, mime_type, file_size, file_extension,
                storage_path, file_data, candidate_id, instructor_id, source, uploaded_by_user_id
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE_METADATA_SQL = """
            UPDATE documents
            SET title = ?,
                description = ?,
                category = ?,
                visibility = ?,
                candidate_id = ?,
                updated_at = CURRENT_TIMESTAMP
            WHERE document_id = ?
            """;

    private static final String UPDATE_WITH_FILE_SQL = """
            UPDATE documents
            SET title = ?,
                description = ?,
                category = ?,
                visibility = ?,
                candidate_id = ?,
                file_name = ?,
                mime_type = ?,
                file_size = ?,
                file_extension = ?,
                storage_path = ?,
                file_data = ?,
                updated_at = CURRENT_TIMESTAMP
            WHERE document_id = ?
            """;

    private static final String DELETE_SQL = """
            DELETE FROM documents WHERE document_id = ?
            """;

    private static final String FIND_CANDIDATES_BASE_SQL = """
            SELECT candidate_id, instructor_id, first_name, last_name, jmbg
            FROM candidates
            """;

    private static final String FIND_CANDIDATE_CATEGORIES_SQL = """
            SELECT cc.candidate_id, category.category_code
            FROM candidate_categories cc
            JOIN categories category ON category.category_id = cc.category_id
            """;

    private static final String FIND_DOC_TYPES_SQL = """
            SELECT document_type_id, document_name
            FROM document_types
            ORDER BY document_type_id
            """;

    private static final String FIND_CANDIDATE_DOCS_SQL = """
            SELECT candidate_id, document_type_id, status, submission_date, notes
            FROM candidate_documents
            """;

    private static final String UPSERT_CANDIDATE_DOC_SQL = """
            INSERT INTO candidate_documents (candidate_id, document_type_id, status, submission_date, notes)
            VALUES (?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE
                status = VALUES(status),
                submission_date = VALUES(submission_date),
                notes = VALUES(notes)
            """;

    private void ensureSchema(Connection connection) throws SQLException {
        if (schemaReady) {
            return;
        }
        synchronized (MySQLDocumentDAO.class) {
            if (schemaReady) {
                return;
            }
            try (Statement stmt = connection.createStatement()) {
                stmt.execute(CREATE_DOCUMENTS_TABLE_SQL);
                stmt.execute(CREATE_PROCESSED_EMAILS_SQL);

                // Osiguraj fleksibilan VARCHAR(50) na documents.category za sve nove kategorije
                try (ResultSet rs = stmt.executeQuery("""
                        SELECT DATA_TYPE
                        FROM INFORMATION_SCHEMA.COLUMNS
                        WHERE TABLE_SCHEMA = DATABASE()
                          AND TABLE_NAME = 'documents'
                          AND COLUMN_NAME = 'category'
                        """)) {
                    if (rs.next() && "enum".equalsIgnoreCase(rs.getString("DATA_TYPE"))) {
                        stmt.execute("ALTER TABLE documents MODIFY COLUMN category VARCHAR(50) NOT NULL DEFAULT 'OSTALO'");
                    }
                }

                ensureColumn(stmt, "documents", "instructor_id",
                        "ALTER TABLE documents ADD COLUMN instructor_id INT NULL AFTER candidate_id");
                ensureColumn(stmt, "documents", "source",
                        "ALTER TABLE documents ADD COLUMN source VARCHAR(30) NOT NULL DEFAULT 'MANUAL' AFTER instructor_id");
                ensureColumn(stmt, "candidate_documents", "notes",
                        "ALTER TABLE candidate_documents ADD COLUMN notes VARCHAR(255) NULL");
            }
            schemaReady = true;
        }
    }

    private void ensureColumn(Statement stmt, String table, String column, String alterSql) throws SQLException {
        try (ResultSet rs = stmt.executeQuery(
                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = '" + table
                        + "' AND COLUMN_NAME = '" + column + "'")) {
            if (rs.next() && rs.getInt(1) == 0) {
                stmt.execute(alterSql);
            }
        }
    }

    @Override
    public List<Document> findAll(boolean includeAdminOnly) {
        List<Document> list = new ArrayList<>();
        String sql = includeAdminOnly ? FIND_ALL_SQL : FIND_INSTRUCTOR_ACCESSIBLE_SQL;
        try (Connection connection = DatabaseConnection.getConnection()) {
            ensureSchema(connection);
            try (PreparedStatement statement = connection.prepareStatement(sql);
                 ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom učitavanja dokumenata.", e);
        }
    }

    @Override
    public Optional<Document> findById(int documentId) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            ensureSchema(connection);
            try (PreparedStatement statement = connection.prepareStatement(FIND_BY_ID_SQL)) {
                statement.setInt(1, documentId);
                try (ResultSet rs = statement.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapRow(rs));
                    }
                    return Optional.empty();
                }
            }
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom pronalaska dokumenta.", e);
        }
    }

    @Override
    public Optional<byte[]> findFileBytesById(int documentId) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            ensureSchema(connection);
            try (PreparedStatement statement = connection.prepareStatement(FIND_BYTES_SQL)) {
                statement.setInt(1, documentId);
                try (ResultSet rs = statement.executeQuery()) {
                    if (rs.next()) {
                        byte[] bytes = rs.getBytes("file_data");
                        if (bytes != null && bytes.length > 0) {
                            return Optional.of(bytes);
                        }
                    }
                    return Optional.empty();
                }
            }
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom čitanja sadržaja dokumenta.", e);
        }
    }

    @Override
    public boolean existsByTitle(String title) {
        if (title == null || title.isBlank()) {
            return false;
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            ensureSchema(connection);
            try (PreparedStatement stmt = connection.prepareStatement(EXISTS_BY_TITLE_SQL)) {
                stmt.setString(1, title.trim());
                try (ResultSet rs = stmt.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom provjere postojanja dokumenta.", e);
        }
    }

    @Override
    public int deleteSeedByTitles(List<String> titles) {
        if (titles == null || titles.isEmpty()) {
            return 0;
        }
        String placeholders = String.join(",", titles.stream().map(t -> "?").toList());
        String sql = "DELETE FROM documents WHERE source = 'SEED' AND title IN (" + placeholders + ")";
        try (Connection connection = DatabaseConnection.getConnection()) {
            ensureSchema(connection);
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                for (int i = 0; i < titles.size(); i++) {
                    stmt.setString(i + 1, titles.get(i));
                }
                return stmt.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom ažuriranja sistemskih dokumenata.", e);
        }
    }

    @Override
    public Optional<Document> findLatestByCandidateAndCategory(int candidateId, DocumentCategory category) {
        if (candidateId <= 0 || category == null) {
            return Optional.empty();
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            ensureSchema(connection);
            try (PreparedStatement stmt = connection.prepareStatement(FIND_BY_CANDIDATE_CAT_SQL)) {
                stmt.setInt(1, candidateId);
                stmt.setString(2, category.name());
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapRow(rs));
                    }
                    return Optional.empty();
                }
            }
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom pronalaska dokumenta kandidata.", e);
        }
    }

    @Override
    public Map<Integer, Document> findLatestByCategoryForCandidates(DocumentCategory category, List<Integer> candidateIds) {
        Map<Integer, Document> result = new HashMap<>();
        if (category == null || candidateIds == null || candidateIds.isEmpty()) {
            return result;
        }
        String placeholders = String.join(",", candidateIds.stream().map(id -> "?").toList());
        String sql = SELECT_BASE_SQL + " WHERE d.category = ? AND d.candidate_id IN (" + placeholders + ") "
                + "ORDER BY d.uploaded_at DESC, d.document_id DESC";
        try (Connection connection = DatabaseConnection.getConnection()) {
            ensureSchema(connection);
            try (PreparedStatement stmt = connection.prepareStatement(sql)) {
                stmt.setString(1, category.name());
                for (int i = 0; i < candidateIds.size(); i++) {
                    stmt.setInt(i + 2, candidateIds.get(i));
                }
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        Document doc = mapRow(rs);
                        if (doc.getCandidateId() != null) {
                            result.putIfAbsent(doc.getCandidateId(), doc);
                        }
                    }
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom dohvaćanja dokumenata za ispite kandidata.", e);
        }
    }

    @Override
    public int insert(Document document) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            ensureSchema(connection);
            try (PreparedStatement statement = connection.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, document.getTitle());
                statement.setString(2, document.getDescription());
                statement.setString(3, document.getCategory().name());
                statement.setString(4, document.getVisibility().name());
                statement.setString(5, document.getFileName());
                statement.setString(6, document.getMimeType());
                statement.setLong(7, document.getFileSize());
                statement.setString(8, document.getFileExtension());
                statement.setString(9, document.getStoragePath());
                if (document.getFileData() != null) {
                    statement.setBytes(10, document.getFileData());
                } else {
                    statement.setNull(10, Types.BLOB);
                }
                if (document.getCandidateId() != null && document.getCandidateId() > 0) {
                    statement.setInt(11, document.getCandidateId());
                } else {
                    statement.setNull(11, Types.INTEGER);
                }
                if (document.getInstructorId() != null && document.getInstructorId() > 0) {
                    statement.setInt(12, document.getInstructorId());
                } else {
                    statement.setNull(12, Types.INTEGER);
                }
                statement.setString(13, document.getSource() != null ? document.getSource() : "MANUAL");
                if (document.getUploadedByUserId() != null && document.getUploadedByUserId() > 0) {
                    statement.setInt(14, document.getUploadedByUserId());
                } else {
                    statement.setNull(14, Types.INTEGER);
                }
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        int id = keys.getInt(1);
                        document.setDocumentId(id);
                        return id;
                    }
                    throw new DAOException("Dokument je dodan, ali ID nije vraćen.");
                }
            }
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom spremanja dokumenta u bazu.", e);
        }
    }

    @Override
    public boolean update(Document document, boolean replaceFile) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            ensureSchema(connection);
            String sql = replaceFile ? UPDATE_WITH_FILE_SQL : UPDATE_METADATA_SQL;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, document.getTitle());
                statement.setString(2, document.getDescription());
                statement.setString(3, document.getCategory().name());
                statement.setString(4, document.getVisibility().name());
                if (document.getCandidateId() != null && document.getCandidateId() > 0) {
                    statement.setInt(5, document.getCandidateId());
                } else {
                    statement.setNull(5, Types.INTEGER);
                }
                if (replaceFile) {
                    statement.setString(6, document.getFileName());
                    statement.setString(7, document.getMimeType());
                    statement.setLong(8, document.getFileSize());
                    statement.setString(9, document.getFileExtension());
                    statement.setString(10, document.getStoragePath());
                    if (document.getFileData() != null) {
                        statement.setBytes(11, document.getFileData());
                    } else {
                        statement.setNull(11, Types.BLOB);
                    }
                    statement.setInt(12, document.getDocumentId());
                } else {
                    statement.setInt(6, document.getDocumentId());
                }
                return statement.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom ažuriranja dokumenta.", e);
        }
    }

    @Override
    public boolean deleteById(int documentId) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            ensureSchema(connection);
            try (PreparedStatement statement = connection.prepareStatement(DELETE_SQL)) {
                statement.setInt(1, documentId);
                return statement.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom brisanja dokumenta.", e);
        }
    }

    @Override
    public List<CandidateDocumentSummary> findCandidateDocumentSummaries(Integer instructorIdFilter) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            ensureSchema(connection);

            List<int[]> typeIds = new ArrayList<>();
            List<String> typeNames = new ArrayList<>();
            try (PreparedStatement stmt = connection.prepareStatement(FIND_DOC_TYPES_SQL);
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    typeIds.add(new int[]{rs.getInt("document_type_id")});
                    typeNames.add(rs.getString("document_name"));
                }
            }

            Map<Integer, List<String>> categoryCodesByCandidate = new HashMap<>();
            try (PreparedStatement stmt = connection.prepareStatement(FIND_CANDIDATE_CATEGORIES_SQL);
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    categoryCodesByCandidate.computeIfAbsent(rs.getInt("candidate_id"), ignored -> new ArrayList<>())
                            .add(rs.getString("category_code"));
                }
            }

            Map<Integer, CandidateDocumentSummary> byCandidate = new LinkedHashMap<>();
            String candSql = instructorIdFilter != null
                    ? FIND_CANDIDATES_BASE_SQL + " WHERE instructor_id = ? ORDER BY last_name, first_name"
                    : FIND_CANDIDATES_BASE_SQL + " ORDER BY last_name, first_name";

            try (PreparedStatement stmt = connection.prepareStatement(candSql)) {
                if (instructorIdFilter != null) {
                    stmt.setInt(1, instructorIdFilter);
                }
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        CandidateDocumentSummary summary = new CandidateDocumentSummary();
                        summary.setCandidateId(rs.getInt("candidate_id"));
                        summary.setInstructorId(rs.getInt("instructor_id"));
                        summary.setFirstName(rs.getString("first_name"));
                        summary.setLastName(rs.getString("last_name"));
                        summary.setJmbg(rs.getString("jmbg"));
                        List<CandidateDocumentItem> items = new ArrayList<>();
                        List<String> categoryCodes = categoryCodesByCandidate.getOrDefault(summary.getCandidateId(), List.of());
                        for (int i = 0; i < typeIds.size(); i++) {
                            String documentName = typeNames.get(i);
                            if (CandidateDocumentRequirements.isRequiredForCandidate(documentName, categoryCodes)) {
                                items.add(new CandidateDocumentItem(typeIds.get(i)[0], documentName, false, null));
                            }
                        }
                        summary.setItems(items);
                        byCandidate.put(summary.getCandidateId(), summary);
                    }
                }
            }

            try (PreparedStatement stmt = connection.prepareStatement(FIND_CANDIDATE_DOCS_SQL);
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    int candidateId = rs.getInt("candidate_id");
                    CandidateDocumentSummary summary = byCandidate.get(candidateId);
                    if (summary == null) {
                        continue;
                    }
                    int docTypeId = rs.getInt("document_type_id");
                    boolean submitted = "SUBMITTED".equalsIgnoreCase(rs.getString("status"));
                    Date subDate = rs.getDate("submission_date");
                    LocalDate localSubDate = subDate != null ? subDate.toLocalDate() : null;
                    String note = rs.getString("notes");
                    if (note != null && !note.isBlank() && (summary.getNote() == null || summary.getNote().isBlank())) {
                        summary.setNote(note);
                    }
                    for (CandidateDocumentItem item : summary.getItems()) {
                        if (item.getDocumentTypeId() == docTypeId) {
                            item.setSubmitted(submitted);
                            item.setSubmissionDate(localSubDate);
                            break;
                        }
                    }
                }
            }

            return new ArrayList<>(byCandidate.values());
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom učitavanja evidencije dokumenata kandidata.", e);
        }
    }

    @Override
    public void saveCandidateDocumentStates(int candidateId, List<CandidateDocumentItem> items, String note) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            ensureSchema(connection);
            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (PreparedStatement stmt = connection.prepareStatement(UPSERT_CANDIDATE_DOC_SQL)) {
                String cleanNote = note == null ? null : note.trim();
                if (cleanNote != null && cleanNote.isEmpty()) {
                    cleanNote = null;
                }
                for (CandidateDocumentItem item : items) {
                    stmt.setInt(1, candidateId);
                    stmt.setInt(2, item.getDocumentTypeId());
                    stmt.setString(3, item.isSubmitted() ? "SUBMITTED" : "MISSING");
                    if (item.isSubmitted()) {
                        LocalDate date = item.getSubmissionDate() != null ? item.getSubmissionDate() : LocalDate.now();
                        stmt.setDate(4, Date.valueOf(date));
                    } else {
                        stmt.setNull(4, Types.DATE);
                    }
                    if (cleanNote != null) {
                        stmt.setString(5, cleanNote);
                    } else {
                        stmt.setNull(5, Types.VARCHAR);
                    }
                    stmt.addBatch();
                }
                stmt.executeBatch();
                connection.commit();
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(previousAutoCommit);
            }
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom spašavanja dokumentacije kandidata.", e);
        }
    }

    @Override
    public void markCandidateDocumentSubmitted(int candidateId, String documentTypeName, String note) {
        if (candidateId <= 0 || documentTypeName == null || documentTypeName.isBlank()) {
            return;
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            ensureSchema(connection);
            int typeId = -1;
            try (PreparedStatement findType = connection.prepareStatement(
                    "SELECT document_type_id FROM document_types WHERE LOWER(document_name) LIKE ? LIMIT 1")) {
                findType.setString(1, "%" + documentTypeName.trim().toLowerCase() + "%");
                try (ResultSet rs = findType.executeQuery()) {
                    if (rs.next()) {
                        typeId = rs.getInt(1);
                    }
                }
            }
            if (typeId <= 0) {
                return;
            }
            try (PreparedStatement upsert = connection.prepareStatement(UPSERT_CANDIDATE_DOC_SQL)) {
                upsert.setInt(1, candidateId);
                upsert.setInt(2, typeId);
                upsert.setString(3, "SUBMITTED");
                upsert.setDate(4, Date.valueOf(LocalDate.now()));
                if (note != null && !note.isBlank()) {
                    upsert.setString(5, note.trim());
                } else {
                    upsert.setNull(5, Types.VARCHAR);
                }
                upsert.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom ažuriranja statusa dokumenta kandidata.", e);
        }
    }

    @Override
    public boolean isEmailProcessed(String messageUid) {
        if (messageUid == null || messageUid.isBlank()) {
            return false;
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            ensureSchema(connection);
            try (PreparedStatement stmt = connection.prepareStatement(
                    "SELECT 1 FROM processed_emails WHERE message_uid = ? LIMIT 1")) {
                stmt.setString(1, messageUid.trim());
                try (ResultSet rs = stmt.executeQuery()) {
                    return rs.next();
                }
            }
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom provjere obrađenih e-mailova.", e);
        }
    }

    @Override
    public void markEmailProcessed(String messageUid, String senderEmail, String subject, int documentsSaved) {
        if (messageUid == null || messageUid.isBlank()) {
            return;
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            ensureSchema(connection);
            try (PreparedStatement stmt = connection.prepareStatement(
                    "INSERT INTO processed_emails (message_uid, sender_email, subject, documents_saved) "
                            + "VALUES (?, ?, ?, ?) ON DUPLICATE KEY UPDATE documents_saved = VALUES(documents_saved)")) {
                stmt.setString(1, messageUid.trim());
                stmt.setString(2, senderEmail);
                stmt.setString(3, subject);
                stmt.setInt(4, documentsSaved);
                stmt.executeUpdate();
            }
        } catch (SQLException e) {
            throw new DAOException("Greška prilikom evidentiranja obrađenog e-maila.", e);
        }
    }

    private Document mapRow(ResultSet rs) throws SQLException {
        Document doc = new Document();
        doc.setDocumentId(rs.getInt("document_id"));
        doc.setTitle(rs.getString("title"));
        doc.setDescription(rs.getString("description"));
        doc.setCategory(DocumentCategory.fromDatabaseValue(rs.getString("category")));
        doc.setVisibility(DocumentVisibility.fromDatabaseValue(rs.getString("visibility")));
        doc.setFileName(rs.getString("file_name"));
        doc.setMimeType(rs.getString("mime_type"));
        doc.setFileSize(rs.getLong("file_size"));
        doc.setFileExtension(rs.getString("file_extension"));
        doc.setStoragePath(rs.getString("storage_path"));

        int candId = rs.getInt("candidate_id");
        doc.setCandidateId(rs.wasNull() ? null : candId);
        doc.setCandidateName(rs.getString("candidate_name"));

        int instrId = rs.getInt("instructor_id");
        doc.setInstructorId(rs.wasNull() ? null : instrId);
        doc.setSource(rs.getString("source"));

        int userId = rs.getInt("uploaded_by_user_id");
        doc.setUploadedByUserId(rs.wasNull() ? null : userId);
        doc.setUploadedByName(rs.getString("uploaded_by_name"));

        Timestamp uploadedTs = rs.getTimestamp("uploaded_at");
        if (uploadedTs != null) {
            doc.setUploadedAt(uploadedTs.toLocalDateTime());
        }
        Timestamp updatedTs = rs.getTimestamp("updated_at");
        if (updatedTs != null) {
            doc.setUpdatedAt(updatedTs.toLocalDateTime());
        }
        return doc;
    }
}
