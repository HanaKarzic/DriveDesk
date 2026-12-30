package ba.unze.drivedesk.drivedesk.model;

import java.time.LocalDateTime;

/**
 * Model obavijesti između administratora i instruktora (DD 35).
 */
public class Notification {

    private int notificationId;
    private int recipientUserId;
    private Integer senderUserId;
    private Integer candidateId;
    private NotificationType notificationType = NotificationType.ADMIN_MESSAGE;
    private String title;
    private String message;
    private boolean read;
    private LocalDateTime readAt;
    private LocalDateTime createdAt;

    // Popunjeno putem JOIN upita za prikaz u interfejsu
    private String recipientName;
    private String senderName;
    private String candidateName;

    public Notification() {
    }

    public Notification(int recipientUserId,
                        Integer senderUserId,
                        Integer candidateId,
                        NotificationType notificationType,
                        String title,
                        String message) {
        this.recipientUserId = recipientUserId;
        this.senderUserId = senderUserId;
        this.candidateId = candidateId;
        this.notificationType = notificationType != null ? notificationType : NotificationType.ADMIN_MESSAGE;
        this.title = title;
        this.message = message;
        this.read = false;
        this.createdAt = LocalDateTime.now();
    }

    public int getNotificationId() {
        return notificationId;
    }

    public void setNotificationId(int notificationId) {
        this.notificationId = notificationId;
    }

    public int getRecipientUserId() {
        return recipientUserId;
    }

    public void setRecipientUserId(int recipientUserId) {
        this.recipientUserId = recipientUserId;
    }

    public Integer getSenderUserId() {
        return senderUserId;
    }

    public void setSenderUserId(Integer senderUserId) {
        this.senderUserId = senderUserId;
    }

    public Integer getCandidateId() {
        return candidateId;
    }

    public void setCandidateId(Integer candidateId) {
        this.candidateId = candidateId;
    }

    public NotificationType getNotificationType() {
        return notificationType;
    }

    public void setNotificationType(NotificationType notificationType) {
        this.notificationType = notificationType != null ? notificationType : NotificationType.ADMIN_MESSAGE;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public LocalDateTime getReadAt() {
        return readAt;
    }

    public void setReadAt(LocalDateTime readAt) {
        this.readAt = readAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public void setRecipientName(String recipientName) {
        this.recipientName = recipientName;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getCandidateName() {
        return candidateName;
    }

    public void setCandidateName(String candidateName) {
        this.candidateName = candidateName;
    }
}
