package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.model.Notification;
import ba.unze.drivedesk.drivedesk.model.User;

import java.util.List;

public interface NotificationDAO {

    int insert(Notification notification);

    List<Notification> findByRecipientUserId(int recipientUserId);

    List<Notification> findSentByUserId(int senderUserId);

    int countUnreadByRecipientUserId(int recipientUserId);

    boolean markAsRead(int notificationId, int recipientUserId);

    boolean markAsUnread(int notificationId, int recipientUserId);

    int markAllAsRead(int recipientUserId);

    boolean deleteById(int notificationId, int ownerUserId);

    List<User> findActiveUsersByRole(String roleName);
}
