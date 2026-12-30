package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.database.DatabaseConnection;
import ba.unze.drivedesk.drivedesk.model.Notification;
import ba.unze.drivedesk.drivedesk.model.NotificationType;
import ba.unze.drivedesk.drivedesk.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class MySQLNotificationDAO implements NotificationDAO {

    private static final String BASE_SELECT = """
            SELECT
                n.notification_id,
                n.recipient_user_id,
                n.sender_user_id,
                n.candidate_id,
                n.notification_type,
                n.title,
                n.message,
                n.is_read,
                n.read_at,
                n.created_at,
                COALESCE(NULLIF(TRIM(CONCAT(COALESCE(ri.first_name, ''), ' ', COALESCE(ri.last_name, ''))), ''), ru.username) AS recipient_name,
                COALESCE(NULLIF(TRIM(CONCAT(COALESCE(si.first_name, ''), ' ', COALESCE(si.last_name, ''))), ''), su.username, 'Sistem DriveDesk') AS sender_name,
                NULLIF(TRIM(CONCAT(COALESCE(c.first_name, ''), ' ', COALESCE(c.last_name, ''))), '') AS candidate_name
            FROM notifications n
            INNER JOIN users ru ON ru.user_id = n.recipient_user_id
            LEFT JOIN instructors ri ON ri.user_id = ru.user_id
            LEFT JOIN users su ON su.user_id = n.sender_user_id
            LEFT JOIN instructors si ON si.user_id = su.user_id
            LEFT JOIN candidates c ON c.candidate_id = n.candidate_id
            """;

    private static final String INSERT_SQL = """
            INSERT INTO notifications (
                recipient_user_id,
                sender_user_id,
                candidate_id,
                notification_type,
                title,
                message,
                is_read,
                read_at,
                created_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String FIND_BY_RECIPIENT_SQL = BASE_SELECT + """
            WHERE n.recipient_user_id = ?
            ORDER BY n.is_read ASC, n.created_at DESC, n.notification_id DESC
            """;

    private static final String FIND_SENT_BY_USER_SQL = BASE_SELECT + """
            WHERE n.sender_user_id = ?
            ORDER BY n.created_at DESC, n.notification_id DESC
            """;

    private static final String COUNT_UNREAD_SQL = """
            SELECT COUNT(*) FROM notifications
            WHERE recipient_user_id = ? AND is_read = FALSE
            """;

    private static final String MARK_READ_SQL = """
            UPDATE notifications
            SET is_read = TRUE, read_at = COALESCE(read_at, NOW())
            WHERE notification_id = ? AND recipient_user_id = ?
            """;

    private static final String MARK_UNREAD_SQL = """
            UPDATE notifications
            SET is_read = FALSE, read_at = NULL
            WHERE notification_id = ? AND recipient_user_id = ?
            """;

    private static final String MARK_ALL_READ_SQL = """
            UPDATE notifications
            SET is_read = TRUE, read_at = COALESCE(read_at, NOW())
            WHERE recipient_user_id = ? AND is_read = FALSE
            """;

    private static final String DELETE_SQL = """
            DELETE FROM notifications
            WHERE notification_id = ? AND (recipient_user_id = ? OR sender_user_id = ?)
            """;

    private static final String FIND_USERS_BY_ROLE_SQL = """
            SELECT u.user_id, u.username, u.password_hash, r.role_name, u.is_active
            FROM users u
            INNER JOIN roles r ON r.role_id = u.role_id
            WHERE r.role_name = ? AND u.is_active = TRUE
            ORDER BY u.username ASC
            """;

    @Override
    public int insert(Notification notification) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, notification.getRecipientUserId());
            if (notification.getSenderUserId() != null) {
                ps.setInt(2, notification.getSenderUserId());
            } else {
                ps.setNull(2, Types.INTEGER);
            }
            if (notification.getCandidateId() != null) {
                ps.setInt(3, notification.getCandidateId());
            } else {
                ps.setNull(3, Types.INTEGER);
            }
            ps.setString(4, notification.getNotificationType().name());
            ps.setString(5, notification.getTitle());
            ps.setString(6, notification.getMessage());
            ps.setBoolean(7, notification.isRead());
            if (notification.getReadAt() != null) {
                ps.setTimestamp(8, Timestamp.valueOf(notification.getReadAt()));
            } else {
                ps.setNull(8, Types.TIMESTAMP);
            }
            LocalDateTime created = notification.getCreatedAt() != null ? notification.getCreatedAt() : LocalDateTime.now();
            ps.setTimestamp(9, Timestamp.valueOf(created));

            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    notification.setNotificationId(id);
                    return id;
                }
            }
            throw new DAOException("Nije dobijen ID za novu obavijest.");
        } catch (SQLException e) {
            throw new DAOException("Greška pri upisu obavijesti: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Notification> findByRecipientUserId(int recipientUserId) {
        List<Notification> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_BY_RECIPIENT_SQL)) {
            ps.setInt(1, recipientUserId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DAOException("Greška pri učitavanju obavijesti: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Notification> findSentByUserId(int senderUserId) {
        List<Notification> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_SENT_BY_USER_SQL)) {
            ps.setInt(1, senderUserId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DAOException("Greška pri učitavanju poslanih obavijesti: " + e.getMessage(), e);
        }
    }

    @Override
    public int countUnreadByRecipientUserId(int recipientUserId) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(COUNT_UNREAD_SQL)) {
            ps.setInt(1, recipientUserId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DAOException("Greška pri brojanju nepročitanih obavijesti: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean markAsRead(int notificationId, int recipientUserId) {
        return updateReadFlag(MARK_READ_SQL, notificationId, recipientUserId);
    }

    @Override
    public boolean markAsUnread(int notificationId, int recipientUserId) {
        return updateReadFlag(MARK_UNREAD_SQL, notificationId, recipientUserId);
    }

    private boolean updateReadFlag(String sql, int notificationId, int recipientUserId) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, notificationId);
            ps.setInt(2, recipientUserId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DAOException("Greška pri ažuriranju statusa obavijesti: " + e.getMessage(), e);
        }
    }

    @Override
    public int markAllAsRead(int recipientUserId) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(MARK_ALL_READ_SQL)) {
            ps.setInt(1, recipientUserId);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DAOException("Greška pri označavanju svih obavijesti pročitanim: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(int notificationId, int ownerUserId) {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(DELETE_SQL)) {
            ps.setInt(1, notificationId);
            ps.setInt(2, ownerUserId);
            ps.setInt(3, ownerUserId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DAOException("Greška pri brisanju obavijesti: " + e.getMessage(), e);
        }
    }

    @Override
    public List<User> findActiveUsersByRole(String roleName) {
        List<User> users = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_USERS_BY_ROLE_SQL)) {
            ps.setString(1, roleName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(new User(
                            rs.getInt("user_id"),
                            rs.getString("username"),
                            rs.getString("password_hash"),
                            rs.getString("role_name"),
                            rs.getBoolean("is_active")
                    ));
                }
            }
            return users;
        } catch (SQLException e) {
            throw new DAOException("Greška pri dohvaćanju korisnika po ulozi: " + e.getMessage(), e);
        }
    }

    private Notification mapRow(ResultSet rs) throws SQLException {
        Notification n = new Notification();
        n.setNotificationId(rs.getInt("notification_id"));
        n.setRecipientUserId(rs.getInt("recipient_user_id"));

        int senderId = rs.getInt("sender_user_id");
        n.setSenderUserId(rs.wasNull() ? null : senderId);

        int candidateId = rs.getInt("candidate_id");
        n.setCandidateId(rs.wasNull() ? null : candidateId);

        n.setNotificationType(NotificationType.fromDbValue(rs.getString("notification_type")));
        n.setTitle(rs.getString("title"));
        n.setMessage(rs.getString("message"));
        n.setRead(rs.getBoolean("is_read"));

        Timestamp readAt = rs.getTimestamp("read_at");
        n.setReadAt(readAt != null ? readAt.toLocalDateTime() : null);

        Timestamp createdAt = rs.getTimestamp("created_at");
        n.setCreatedAt(createdAt != null ? createdAt.toLocalDateTime() : null);

        n.setRecipientName(rs.getString("recipient_name"));
        n.setSenderName(rs.getString("sender_name"));
        n.setCandidateName(rs.getString("candidate_name"));
        return n;
    }
}
