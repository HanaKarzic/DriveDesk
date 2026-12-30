package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLNotificationDAO;
import ba.unze.drivedesk.drivedesk.dao.NotificationDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Notification;
import ba.unze.drivedesk.drivedesk.model.NotificationType;
import ba.unze.drivedesk.drivedesk.model.User;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Poslovna logika za sistem obavijesti između administratora i instruktora (DD 35).
 */
public class NotificationService {

    private final NotificationDAO notificationDAO;
    private final InstructorDAO instructorDAO;

    public NotificationService() {
        this(new MySQLNotificationDAO(), new MySQLInstructorDAO());
    }

    public NotificationService(NotificationDAO notificationDAO, InstructorDAO instructorDAO) {
        this.notificationDAO = Objects.requireNonNull(notificationDAO, "NotificationDAO je obavezan.");
        this.instructorDAO = Objects.requireNonNull(instructorDAO, "InstructorDAO je obavezan.");
    }

    public int notifyCandidateAssigned(User sender,
                                       Candidate candidate,
                                       Instructor targetInstructor,
                                       String categoryCode,
                                       boolean isReassignment) {
        if (sender == null || !sender.isActive() || !"ADMIN".equalsIgnoreCase(sender.getRoleName())
                || candidate == null || candidate.getCandidateId() <= 0
                || targetInstructor == null || !targetInstructor.isActive() || targetInstructor.getUserId() <= 0) {
            return 0;
        }
        String senderLabel = (sender != null && sender.getUsername() != null && !sender.getUsername().isBlank())
                ? sender.getUsername()
                : "Administrator";
        String candidateName = ((candidate.getFirstName() != null ? candidate.getFirstName() : "")
                + " " + (candidate.getLastName() != null ? candidate.getLastName() : "")).trim();
        if (candidateName.isEmpty()) {
            candidateName = "Kandidat #" + candidate.getCandidateId();
        }
        String catInfo = (categoryCode != null && !categoryCode.isBlank()) ? " (Kat. " + categoryCode.trim() + ")" : "";

        NotificationType type = isReassignment
                ? NotificationType.CANDIDATE_REASSIGNED
                : NotificationType.CANDIDATE_ASSIGNED;
        String title = isReassignment
                ? "Preraspodijeljen Vam je kandidat"
                : "Dodijeljen Vam je novi kandidat";
        String message = isReassignment
                ? "Administrator (" + senderLabel + ") Vam je preraspodijelio kandidata " + candidateName + catInfo
                + ". Provjerite dosje i raspored obuke."
                : "Administrator (" + senderLabel + ") Vam je dodijelio novog kandidata " + candidateName + catInfo
                + ". Evidencija obuke je spremna u Vašem pregledu.";

        Notification n = new Notification(
                targetInstructor.getUserId(),
                sender != null ? sender.getUserId() : null,
                candidate.getCandidateId() > 0 ? candidate.getCandidateId() : null,
                type,
                title,
                message
        );
        n.setCreatedAt(LocalDateTime.now());
        return notificationDAO.insert(n);
    }

    public int sendMessage(User sender,
                           int recipientUserId,
                           NotificationType type,
                           String title,
                           String message,
                           Integer candidateId) {
        if (sender == null || !sender.isActive()) {
            throw new SecurityException("Potreban je aktivan korisnički račun za slanje obavijesti.");
        }
        if (recipientUserId <= 0) {
            throw new IllegalArgumentException("Odaberite primaoca poruke.");
        }
        String cleanTitle = title == null ? "" : title.trim();
        String cleanMessage = message == null ? "" : message.trim();
        if (cleanTitle.length() < 3) {
            throw new IllegalArgumentException("Naslov poruke mora sadržavati najmanje 3 znaka.");
        }
        if (cleanTitle.length() > 150) {
            throw new IllegalArgumentException("Naslov poruke može imati najviše 150 znakova.");
        }
        if (cleanMessage.length() < 3) {
            throw new IllegalArgumentException("Tekst poruke ne smije biti prazan.");
        }

        boolean admin = "ADMIN".equalsIgnoreCase(sender.getRoleName());
        boolean instructor = "EMPLOYEE".equalsIgnoreCase(sender.getRoleName())
                || "INSTRUCTOR".equalsIgnoreCase(sender.getRoleName());
        if (!admin && !instructor) {
            throw new SecurityException("Ovaj račun nema pravo slanja obavijesti.");
        }
        boolean allowedRecipient = admin
                ? getAvailableInstructors().stream().anyMatch(i -> i.getUserId() == recipientUserId)
                : instructorDAO.findByUserId(sender.getUserId()).filter(Instructor::isActive).isPresent()
                  && getActiveAdminUsers().stream().anyMatch(u -> u.getUserId() == recipientUserId);
        if (!allowedRecipient || recipientUserId == sender.getUserId()) {
            throw new SecurityException("Odaberite aktivnog primaoca odgovarajuće uloge.");
        }

        NotificationType effectiveType = type != null
                ? type
                : ("ADMIN".equalsIgnoreCase(sender.getRoleName())
                ? NotificationType.ADMIN_MESSAGE
                : NotificationType.INSTRUCTOR_REPLY);

        Notification notification = new Notification(
                recipientUserId,
                sender.getUserId(),
                candidateId,
                effectiveType,
                cleanTitle,
                cleanMessage
        );
        return notificationDAO.insert(notification);
    }

    public int broadcastToAllInstructors(User adminSender, String title, String message) {
        if (adminSender == null || !adminSender.isActive() || !"ADMIN".equalsIgnoreCase(adminSender.getRoleName())) {
            throw new SecurityException("Samo administrator može poslati obavijest svim instruktorima.");
        }
        List<Instructor> instructors = getAvailableInstructors();
        int sent = 0;
        for (Instructor inst : instructors) {
            if (inst.getUserId() > 0 && inst.getUserId() != adminSender.getUserId()) {
                sendMessage(adminSender, inst.getUserId(), NotificationType.ADMIN_MESSAGE, title, message, null);
                sent++;
            }
        }
        return sent;
    }

    public List<Notification> getInbox(int userId) {
        return notificationDAO.findByRecipientUserId(userId);
    }

    public List<Notification> getSent(int userId) {
        return notificationDAO.findSentByUserId(userId);
    }

    public int getUnreadCount(int userId) {
        return notificationDAO.countUnreadByRecipientUserId(userId);
    }

    public boolean markRead(int notificationId, int userId) {
        return notificationDAO.markAsRead(notificationId, userId);
    }

    public boolean markUnread(int notificationId, int userId) {
        return notificationDAO.markAsUnread(notificationId, userId);
    }

    public int markAllRead(int userId) {
        return notificationDAO.markAllAsRead(userId);
    }

    public boolean deleteNotification(int notificationId, int ownerUserId) {
        return notificationDAO.deleteById(notificationId, ownerUserId);
    }

    public List<User> getActiveAdminUsers() {
        return notificationDAO.findActiveUsersByRole("ADMIN");
    }

    public List<Instructor> getAvailableInstructors() {
        return instructorDAO.findAll().stream().filter(Instructor::isActive).toList();
    }
}
