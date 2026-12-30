package ba.unze.drivedesk.drivedesk.service;

import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.NotificationDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Notification;
import ba.unze.drivedesk.drivedesk.model.NotificationType;
import ba.unze.drivedesk.drivedesk.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class NotificationServiceTest {

    private InMemoryNotificationDAO notificationDAO;
    private NotificationService service;
    private User adminUser;
    private User instructorUser1;
    private User instructorUser2;
    private Instructor instructor1;
    private Instructor instructor2;

    @BeforeEach
    void setUp() {
        notificationDAO = new InMemoryNotificationDAO();
        adminUser = new User(1, "admin", "hash", "ADMIN", true);
        instructorUser1 = new User(10, "amir.h", "hash", "EMPLOYEE", true);
        instructorUser2 = new User(11, "lejla.k", "hash", "EMPLOYEE", true);

        instructor1 = new Instructor(100, 10, "Amir", "Hadžić", "061-111-111", "amir@drivedesk.ba");
        instructor2 = new Instructor(101, 11, "Lejla", "Kovačević", "061-222-222", "lejla@drivedesk.ba");

        InstructorDAO instructorDAO = new StubInstructorDAO(List.of(instructor1, instructor2));
        service = new NotificationService(notificationDAO, instructorDAO);
    }

    @Test
    void shouldCreateAssignmentAndReassignmentNotifications() {
        Candidate candidate = new Candidate();
        candidate.setCandidateId(55);
        candidate.setFirstName("Tarik");
        candidate.setLastName("Delić");

        int id1 = service.notifyCandidateAssigned(adminUser, candidate, instructor1, "B", false);
        int id2 = service.notifyCandidateAssigned(adminUser, candidate, instructor2, "B", true);

        assertTrue(id1 > 0);
        assertTrue(id2 > 0);

        List<Notification> inst1Inbox = service.getInbox(instructorUser1.getUserId());
        assertEquals(1, inst1Inbox.size());
        assertEquals(NotificationType.CANDIDATE_ASSIGNED, inst1Inbox.get(0).getNotificationType());
        assertFalse(inst1Inbox.get(0).isRead());
        assertTrue(inst1Inbox.get(0).getMessage().contains("Tarik Delić"));

        List<Notification> inst2Inbox = service.getInbox(instructorUser2.getUserId());
        assertEquals(1, inst2Inbox.size());
        assertEquals(NotificationType.CANDIDATE_REASSIGNED, inst2Inbox.get(0).getNotificationType());
        assertTrue(inst2Inbox.get(0).getTitle().toLowerCase().contains("preraspodijeljen"));
    }

    @Test
    void shouldIsolateNotificationsPerUserAndTrackReadState() {
        int id1 = service.sendMessage(adminUser, instructorUser1.getUserId(), null, "Raspored", "Sastanak sutra u 09:00.", null);
        service.sendMessage(adminUser, instructorUser1.getUserId(), null, "Vozilo", "Tehnički pregled je u petak.", null);
        service.sendMessage(adminUser, instructorUser2.getUserId(), null, "Ispit", "Provjerite ljekarsko uvjerenje.", null);

        assertEquals(2, service.getUnreadCount(instructorUser1.getUserId()));
        assertEquals(1, service.getUnreadCount(instructorUser2.getUserId()));

        assertTrue(service.markRead(id1, instructorUser1.getUserId()));
        assertEquals(1, service.getUnreadCount(instructorUser1.getUserId()));

        assertTrue(service.markUnread(id1, instructorUser1.getUserId()));
        assertEquals(2, service.getUnreadCount(instructorUser1.getUserId()));

        assertEquals(2, service.markAllRead(instructorUser1.getUserId()));
        assertEquals(0, service.getUnreadCount(instructorUser1.getUserId()));
        assertEquals(1, service.getUnreadCount(instructorUser2.getUserId()));
    }

    @Test
    void shouldValidateMessageInputsAndEnforceAdminBroadcastRole() {
        assertThrows(IllegalArgumentException.class,
                () -> service.sendMessage(adminUser, 0, null, "Naslov", "Poruka", null));
        assertThrows(IllegalArgumentException.class,
                () -> service.sendMessage(adminUser, instructorUser1.getUserId(), null, "Hi", "Ispravna poruka", null));
        assertThrows(IllegalArgumentException.class,
                () -> service.sendMessage(adminUser, instructorUser1.getUserId(), null, "Naslov", "ab", null));

        assertThrows(SecurityException.class,
                () -> service.broadcastToAllInstructors(instructorUser1, "Obavijest", "Neovlašteno slanje."));

        int count = service.broadcastToAllInstructors(adminUser, "Grupna obavijest", "Sutra nema jutarnjih termina.");
        assertEquals(2, count);
        assertEquals(1, service.getInbox(instructorUser1.getUserId()).size());
        assertEquals(1, service.getInbox(instructorUser2.getUserId()).size());
    }

    private static final class InMemoryNotificationDAO implements NotificationDAO {
        private final List<Notification> store = new ArrayList<>();
        private final AtomicInteger seq = new AtomicInteger(1);

        @Override
        public int insert(Notification notification) {
            int id = seq.getAndIncrement();
            notification.setNotificationId(id);
            if (notification.getCreatedAt() == null) {
                notification.setCreatedAt(LocalDateTime.now());
            }
            store.add(notification);
            return id;
        }

        @Override
        public List<Notification> findByRecipientUserId(int recipientUserId) {
            return store.stream()
                    .filter(n -> n.getRecipientUserId() == recipientUserId)
                    .sorted(Comparator.comparing(Notification::getCreatedAt).reversed())
                    .toList();
        }

        @Override
        public List<Notification> findSentByUserId(int senderUserId) {
            return store.stream()
                    .filter(n -> n.getSenderUserId() != null && n.getSenderUserId() == senderUserId)
                    .sorted(Comparator.comparing(Notification::getCreatedAt).reversed())
                    .toList();
        }

        @Override
        public int countUnreadByRecipientUserId(int recipientUserId) {
            return (int) store.stream()
                    .filter(n -> n.getRecipientUserId() == recipientUserId && !n.isRead())
                    .count();
        }

        @Override
        public boolean markAsRead(int notificationId, int recipientUserId) {
            for (Notification n : store) {
                if (n.getNotificationId() == notificationId && n.getRecipientUserId() == recipientUserId) {
                    n.setRead(true);
                    n.setReadAt(LocalDateTime.now());
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean markAsUnread(int notificationId, int recipientUserId) {
            for (Notification n : store) {
                if (n.getNotificationId() == notificationId && n.getRecipientUserId() == recipientUserId) {
                    n.setRead(false);
                    n.setReadAt(null);
                    return true;
                }
            }
            return false;
        }

        @Override
        public int markAllAsRead(int recipientUserId) {
            int updated = 0;
            for (Notification n : store) {
                if (n.getRecipientUserId() == recipientUserId && !n.isRead()) {
                    n.setRead(true);
                    n.setReadAt(LocalDateTime.now());
                    updated++;
                }
            }
            return updated;
        }

        @Override
        public boolean deleteById(int notificationId, int ownerUserId) {
            return store.removeIf(n -> n.getNotificationId() == notificationId
                    && (n.getRecipientUserId() == ownerUserId
                    || (n.getSenderUserId() != null && n.getSenderUserId() == ownerUserId)));
        }

        @Override
        public List<User> findActiveUsersByRole(String roleName) {
            return List.of();
        }
    }

    private static final class StubInstructorDAO implements InstructorDAO {
        @Override public int createInstructorWithAccount(ba.unze.drivedesk.drivedesk.model.Instructor i, String u, String p) { return 1; }
        @Override public java.util.List<ba.unze.drivedesk.drivedesk.model.Instructor> findFiltered(String q, String c, Boolean a, Boolean s) { return java.util.Collections.emptyList(); }
        @Override public boolean updateStatus(int id, boolean active) { return true; }
        private final List<Instructor> instructors;

        private StubInstructorDAO(List<Instructor> instructors) {
            this.instructors = instructors;
        }

        @Override
        public int insert(Instructor instructor) {
            return 0;
        }

        @Override
        public Optional<Instructor> findById(int instructorId) {
            return instructors.stream().filter(i -> i.getInstructorId() == instructorId).findFirst();
        }

        @Override
        public Optional<Instructor> findByUserId(int userId) {
            return instructors.stream().filter(i -> i.getUserId() == userId).findFirst();
        }

        @Override
        public List<Instructor> findAll() {
            return instructors;
        }

        @Override
        public boolean update(Instructor instructor) {
            return false;
        }

        @Override
        public boolean deleteById(int instructorId) {
            return false;
        }
    }
}
