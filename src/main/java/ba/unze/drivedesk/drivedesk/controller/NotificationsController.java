package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.dao.CandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.DAOException;
import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLCandidateDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.model.Candidate;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Notification;
import ba.unze.drivedesk.drivedesk.model.NotificationType;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.service.NotificationService;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.IntConsumer;

public class NotificationsController {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy. HH:mm");
    private static final Locale BS_LOCALE = Locale.forLanguageTag("bs-BA");

    private enum FilterTab {
        ALL, UNREAD, READ, SENT
    }

    private record RecipientOption(Integer userId, String label, boolean broadcastAll) {
        @Override
        public String toString() {
            return label;
        }
    }

    private final NotificationService notificationService = new NotificationService();
    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();
    private final CandidateDAO candidateDAO = new MySQLCandidateDAO();

    private User currentUser;
    private boolean isAdmin;
    private Integer currentInstructorId;
    private FilterTab activeTab = FilterTab.ALL;
    private List<Notification> inboxItems = List.of();
    private List<Notification> sentItems = List.of();
    private IntConsumer onUnreadCountChanged;

    @FXML private Label heroUnreadBadge;
    @FXML private Label heroSubtitleLabel;
    @FXML private Button markAllReadBtn;
    @FXML private Button toggleComposeBtn;
    @FXML private Label statusBannerLabel;

    @FXML private Label kpiTotalLabel;
    @FXML private Label kpiUnreadLabel;
    @FXML private Label kpiReadLabel;
    @FXML private Label kpiSentLabel;

    @FXML private VBox composePanel;
    @FXML private Label composeHintLabel;
    @FXML private ComboBox<RecipientOption> recipientComboBox;
    @FXML private ComboBox<Candidate> candidateComboBox;
    @FXML private TextField titleField;
    @FXML private TextArea messageArea;
    @FXML private Label composeFeedbackLabel;
    @FXML private Button sendMessageBtn;

    @FXML private Button tabAllBtn;
    @FXML private Button tabUnreadBtn;
    @FXML private Button tabReadBtn;
    @FXML private Button tabSentBtn;
    @FXML private TextField searchField;

    @FXML private VBox notificationsList;
    @FXML private VBox emptyStateBox;
    @FXML private Label emptyStateDescLabel;

    @FXML
    private void initialize() {
        currentUser = UserSession.getCurrentUser();
        if (currentUser != null && !currentUser.isActive()) currentUser = null;
        isAdmin = currentUser != null && "ADMIN".equalsIgnoreCase(currentUser.getRoleName());

        configureConverters();

        if (searchField != null) {
            searchField.textProperty().addListener((obs, oldVal, newVal) -> renderList());
        }

        if (heroSubtitleLabel != null) {
            heroSubtitleLabel.setText(isAdmin
                    ? "Šaljite poruke instruktorima i pratite potvrde te odgovore unutar sistema"
                    : "Pregled obavijesti o dodijeljenim kandidatima i direktna poruka administratoru");
        }
        if (composeHintLabel != null) {
            composeHintLabel.setText(isAdmin
                    ? "Odaberite jednog instruktora ili grupnu obavijest svim instruktorima."
                    : "Odaberite administratora kojem želite poslati poruku ili odgovor.");
        }

        loadComposeOptions();
        refreshAll();
    }

    public void setOnUnreadCountChanged(IntConsumer callback) {
        this.onUnreadCountChanged = callback;
        if (currentUser != null) {
            int unread = (int) inboxItems.stream().filter(n -> !n.isRead()).count();
            callback.accept(unread);
        }
    }

    /** Opens the existing compose panel when invoked from the dashboard popover. */
    public void openComposeFromPopover() {
        if (composePanel != null && !composePanel.isVisible()) {
            toggleComposeForm();
        }
    }

    private void configureConverters() {
        if (candidateComboBox != null) {
            candidateComboBox.setConverter(new StringConverter<>() {
                @Override
                public String toString(Candidate c) {
                    if (c == null) {
                        return "Bez povezanog kandidata";
                    }
                    return (safe(c.getFirstName()) + " " + safe(c.getLastName())).trim();
                }

                @Override
                public Candidate fromString(String s) {
                    return null;
                }
            });
        }
    }

    private void loadComposeOptions() {
        if (currentUser == null) {
            return;
        }
        List<RecipientOption> recipients = new ArrayList<>();
        try {
            if (isAdmin) {
                recipients.add(new RecipientOption(null, "Svi instruktori (grupna obavijest)", true));
                List<Instructor> instructors = notificationService.getAvailableInstructors();
                for (Instructor inst : instructors) {
                    if (inst.getUserId() > 0 && inst.getUserId() != currentUser.getUserId()) {
                        String fullName = (safe(inst.getFirstName()) + " " + safe(inst.getLastName())).trim();
                        recipients.add(new RecipientOption(
                                inst.getUserId(),
                                (fullName.isEmpty() ? "Instruktor #" + inst.getInstructorId() : fullName) + " (Instruktor)",
                                false
                        ));
                    }
                }
            } else {
                Optional<Instructor> myInst = instructorDAO.findByUserId(currentUser.getUserId())
                        .filter(Instructor::isActive);
                myInst.ifPresent(inst -> currentInstructorId = inst.getInstructorId());
                List<User> admins = myInst.isPresent() ? notificationService.getActiveAdminUsers() : List.of();
                for (User admin : admins) {
                    if (admin.getUserId() > 0 && admin.getUserId() != currentUser.getUserId()) {
                        recipients.add(new RecipientOption(admin.getUserId(), admin.getUsername() + " (Administrator)", false));
                    }
                }
            }
        } catch (RuntimeException ex) {
            showBanner("Nije moguće učitati listu primalaca: " + safeMessage(ex), true);
        }

        if (recipientComboBox != null) {
            recipientComboBox.setItems(FXCollections.observableArrayList(recipients));
            if (!recipients.isEmpty()) {
                recipientComboBox.setValue(recipients.get(0));
            }
        }

        List<Candidate> candOptions = new ArrayList<>();
        candOptions.add(null);
        try {
            List<Candidate> loaded = isAdmin ? candidateDAO.findAll()
                    : currentInstructorId == null ? List.of() : candidateDAO.findByInstructorId(currentInstructorId);
            for (Candidate c : loaded) {
                if (!c.isArchived()) candOptions.add(c);
            }
        } catch (RuntimeException ignored) {
        }
        if (candidateComboBox != null) {
            candidateComboBox.setItems(FXCollections.observableArrayList(candOptions));
            candidateComboBox.setValue(null);
        }
    }

    @FXML
    private void refreshAll() {
        hideBanner();
        if (currentUser == null) {
            inboxItems = List.of();
            sentItems = List.of();
            updateKpis();
            renderList();
            return;
        }
        try {
            inboxItems = notificationService.getInbox(currentUser.getUserId());
            sentItems = notificationService.getSent(currentUser.getUserId());
        } catch (RuntimeException ex) {
            inboxItems = List.of();
            sentItems = List.of();
            showBanner("Greška pri učitavanju obavijesti. Provjerite da li je pokrenuta SQL skripta 15_notifications_system.sql i konekcija na bazu. (" + safeMessage(ex) + ")", true);
        }
        updateKpis();
        renderList();
    }

    private void updateKpis() {
        int total = inboxItems.size();
        int unread = (int) inboxItems.stream().filter(n -> !n.isRead()).count();
        int read = total - unread;
        int sent = sentItems.size();

        if (kpiTotalLabel != null) kpiTotalLabel.setText(String.valueOf(total));
        if (kpiUnreadLabel != null) kpiUnreadLabel.setText(String.valueOf(unread));
        if (kpiReadLabel != null) kpiReadLabel.setText(String.valueOf(read));
        if (kpiSentLabel != null) kpiSentLabel.setText(String.valueOf(sent));
        if (heroUnreadBadge != null) {
            heroUnreadBadge.setText(unread == 1 ? "1 nepročitana" : unread + " nepročitanih");
        }
        if (markAllReadBtn != null) {
            markAllReadBtn.setDisable(unread == 0);
        }
        if (onUnreadCountChanged != null) {
            onUnreadCountChanged.accept(unread);
        }
    }

    @FXML
    private void selectTabAll() {
        activeTab = FilterTab.ALL;
        updateTabStyles();
        renderList();
    }

    @FXML
    private void selectTabUnread() {
        activeTab = FilterTab.UNREAD;
        updateTabStyles();
        renderList();
    }

    @FXML
    private void selectTabRead() {
        activeTab = FilterTab.READ;
        updateTabStyles();
        renderList();
    }

    @FXML
    private void selectTabSent() {
        activeTab = FilterTab.SENT;
        updateTabStyles();
        renderList();
    }

    private void updateTabStyles() {
        setTabActive(tabAllBtn, activeTab == FilterTab.ALL);
        setTabActive(tabUnreadBtn, activeTab == FilterTab.UNREAD);
        setTabActive(tabReadBtn, activeTab == FilterTab.READ);
        setTabActive(tabSentBtn, activeTab == FilterTab.SENT);
    }

    private void setTabActive(Button btn, boolean active) {
        if (btn == null) return;
        btn.getStyleClass().remove("notif-tab-active");
        if (active) {
            btn.getStyleClass().add("notif-tab-active");
        }
    }

    private void renderList() {
        if (notificationsList == null) return;
        notificationsList.getChildren().clear();

        String query = searchField != null && searchField.getText() != null
                ? searchField.getText().trim().toLowerCase(BS_LOCALE)
                : "";

        List<Notification> source = switch (activeTab) {
            case UNREAD -> inboxItems.stream().filter(n -> !n.isRead()).toList();
            case READ -> inboxItems.stream().filter(Notification::isRead).toList();
            case SENT -> sentItems;
            default -> inboxItems;
        };

        List<Notification> filtered = source.stream().filter(n -> {
            if (query.isEmpty()) return true;
            String haystack = (safe(n.getTitle()) + " " + safe(n.getMessage()) + " "
                    + safe(n.getSenderName()) + " " + safe(n.getRecipientName()) + " "
                    + safe(n.getCandidateName())).toLowerCase(BS_LOCALE);
            return haystack.contains(query);
        }).toList();

        boolean empty = filtered.isEmpty();
        if (emptyStateBox != null) {
            emptyStateBox.setVisible(empty);
            emptyStateBox.setManaged(empty);
        }
        if (emptyStateDescLabel != null) {
            emptyStateDescLabel.setText(switch (activeTab) {
                case UNREAD -> "Trenutno nemate nepročitanih obavijesti.";
                case READ -> "Još nemate pročitanih obavijesti.";
                case SENT -> "Još niste poslali nijednu poruku.";
                default -> "Ovdje će se pojaviti obavijesti o dodijeljenim kandidatima i poruke.";
            });
        }

        boolean isSentTab = activeTab == FilterTab.SENT;
        for (Notification n : filtered) {
            notificationsList.getChildren().add(buildNotificationCard(n, isSentTab));
        }
    }

    private VBox buildNotificationCard(Notification n, boolean isSentTab) {
        VBox card = new VBox(8);
        card.getStyleClass().add("notif-card");
        card.getStyleClass().add((!isSentTab && !n.isRead()) ? "notif-card-unread" : "notif-card-read");

        HBox topRow = new HBox(8);
        topRow.setAlignment(Pos.CENTER_LEFT);

        if (!isSentTab) {
            Label stateBadge = new Label(n.isRead() ? "Pročitano" : "NOVO");
            stateBadge.getStyleClass().add(n.isRead() ? "notif-badge-read" : "notif-badge-new");
            topRow.getChildren().add(stateBadge);
        } else {
            Label stateBadge = new Label(n.isRead() ? "Primalac pročitao" : "Poslano");
            stateBadge.getStyleClass().add(n.isRead() ? "notif-badge-read" : "notif-badge-type");
            topRow.getChildren().add(stateBadge);
        }

        NotificationType type = n.getNotificationType() != null ? n.getNotificationType() : NotificationType.ADMIN_MESSAGE;
        Label typeBadge = new Label(type.getDisplayLabel());
        boolean isAssign = type == NotificationType.CANDIDATE_ASSIGNED || type == NotificationType.CANDIDATE_REASSIGNED;
        typeBadge.getStyleClass().add(isAssign ? "notif-badge-assign" : "notif-badge-type");
        topRow.getChildren().add(typeBadge);

        if (n.getCandidateName() != null && !n.getCandidateName().isBlank()) {
            Label candBadge = new Label("Kandidat: " + n.getCandidateName().trim());
            candBadge.getStyleClass().add("notif-badge-candidate");
            topRow.getChildren().add(candBadge);
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        topRow.getChildren().add(spacer);

        String dateStr = n.getCreatedAt() != null ? n.getCreatedAt().format(DT_FMT) : "—";
        Label dateLbl = new Label(dateStr);
        dateLbl.getStyleClass().add("notif-card-meta");
        topRow.getChildren().add(dateLbl);

        Label titleLbl = new Label(safe(n.getTitle()));
        titleLbl.getStyleClass().add((!isSentTab && !n.isRead()) ? "notif-card-title-unread" : "notif-card-title-read");
        titleLbl.setWrapText(true);

        Label bodyLbl = new Label(safe(n.getMessage()));
        bodyLbl.getStyleClass().add("notif-card-body");
        bodyLbl.setWrapText(true);

        HBox footerRow = new HBox(8);
        footerRow.setAlignment(Pos.CENTER_LEFT);

        String partyInfo = isSentTab
                ? "Primalac: " + fallback(n.getRecipientName(), "Korisnik #" + n.getRecipientUserId())
                : "Pošiljalac: " + fallback(n.getSenderName(), "Sistem DriveDesk");
        Label metaLbl = new Label(partyInfo);
        metaLbl.getStyleClass().add("notif-card-meta");
        footerRow.getChildren().add(metaLbl);

        Region footSpacer = new Region();
        HBox.setHgrow(footSpacer, Priority.ALWAYS);
        footerRow.getChildren().add(footSpacer);

        if (!isSentTab) {
            Button toggleReadBtn = new Button(n.isRead() ? "Označi nepročitanim" : "Označi pročitanim");
            toggleReadBtn.getStyleClass().add("notif-action-btn");
            toggleReadBtn.setOnAction(e -> handleToggleRead(n));
            footerRow.getChildren().add(toggleReadBtn);

            if (n.getSenderUserId() != null && currentUser != null && n.getSenderUserId() != currentUser.getUserId()) {
                Button replyBtn = new Button("Odgovori");
                replyBtn.getStyleClass().add("notif-action-btn");
                replyBtn.setOnAction(e -> openReplyForm(n));
                footerRow.getChildren().add(replyBtn);
            }
        }

        Button deleteBtn = new Button("Obriši");
        deleteBtn.getStyleClass().add("notif-btn-danger");
        deleteBtn.setOnAction(e -> handleDelete(n));
        footerRow.getChildren().add(deleteBtn);

        card.getChildren().addAll(topRow, titleLbl, bodyLbl, footerRow);
        return card;
    }

    private void handleToggleRead(Notification n) {
        if (currentUser == null) return;
        try {
            if (n.isRead()) {
                notificationService.markUnread(n.getNotificationId(), currentUser.getUserId());
            } else {
                notificationService.markRead(n.getNotificationId(), currentUser.getUserId());
            }
            refreshAll();
        } catch (RuntimeException ex) {
            showBanner("Greška pri promjeni statusa obavijesti: " + safeMessage(ex), true);
        }
    }

    @FXML
    private void handleMarkAllRead() {
        if (currentUser == null) return;
        try {
            int updated = notificationService.markAllRead(currentUser.getUserId());
            refreshAll();
            if (updated > 0) {
                showBanner("Sve obavijesti (" + updated + ") su označene kao pročitane.", false);
            }
        } catch (RuntimeException ex) {
            showBanner("Greška pri označavanju obavijesti: " + safeMessage(ex), true);
        }
    }

    private void handleDelete(Notification n) {
        if (currentUser == null) return;
        try {
            notificationService.deleteNotification(n.getNotificationId(), currentUser.getUserId());
            refreshAll();
        } catch (RuntimeException ex) {
            showBanner("Greška pri brisanju obavijesti: " + safeMessage(ex), true);
        }
    }

    @FXML
    private void toggleComposeForm() {
        if (composePanel == null) return;
        boolean show = !composePanel.isVisible();
        composePanel.setVisible(show);
        composePanel.setManaged(show);
        hideComposeFeedback();
        if (show && titleField != null) {
            titleField.requestFocus();
        }
    }

    @FXML
    private void closeComposeForm() {
        if (composePanel != null) {
            composePanel.setVisible(false);
            composePanel.setManaged(false);
        }
        hideComposeFeedback();
    }

    private void openReplyForm(Notification original) {
        if (composePanel != null) {
            composePanel.setVisible(true);
            composePanel.setManaged(true);
        }
        hideComposeFeedback();
        if (recipientComboBox != null) {
            recipientComboBox.setValue(null);
        }
        if (recipientComboBox != null && original.getSenderUserId() != null) {
            recipientComboBox.getItems().stream()
                    .filter(r -> !r.broadcastAll() && original.getSenderUserId().equals(r.userId()))
                    .findFirst()
                    .ifPresent(recipientComboBox::setValue);
        }
        if (titleField != null) {
            String base = safe(original.getTitle());
            titleField.setText(base.toLowerCase(BS_LOCALE).startsWith("re:") ? base : "Re: " + base);
        }
        if (messageArea != null) {
            messageArea.clear();
            messageArea.requestFocus();
        }
    }

    @FXML
    private void handleSendMessage() {
        hideComposeFeedback();
        if (currentUser == null) {
            showComposeFeedback("Sesija nije aktivna. Prijavite se ponovo.", true);
            return;
        }
        RecipientOption recipient = recipientComboBox != null ? recipientComboBox.getValue() : null;
        if (recipient == null) {
            showComposeFeedback("Odaberite primaoca poruke.", true);
            return;
        }
        String title = titleField != null ? safe(titleField.getText()) : "";
        String body = messageArea != null ? safe(messageArea.getText()) : "";
        Candidate linkedCandidate = candidateComboBox != null ? candidateComboBox.getValue() : null;
        Integer candidateId = linkedCandidate != null ? linkedCandidate.getCandidateId() : null;

        try {
            if (recipient.broadcastAll()) {
                int sent = notificationService.broadcastToAllInstructors(currentUser, title, body);
                showBanner("Grupna obavijest je uspješno poslana na " + sent + " instruktorska računa.", false);
            } else {
                NotificationType type = isAdmin ? NotificationType.ADMIN_MESSAGE : NotificationType.INSTRUCTOR_REPLY;
                notificationService.sendMessage(currentUser, recipient.userId(), type, title, body, candidateId);
                showBanner("Poruka je uspješno poslana.", false);
            }
            if (titleField != null) titleField.clear();
            if (messageArea != null) messageArea.clear();
            if (candidateComboBox != null) candidateComboBox.setValue(null);
            closeComposeForm();
            refreshAll();
        } catch (IllegalArgumentException | SecurityException | DAOException ex) {
            showComposeFeedback(safeMessage(ex), true);
        }
    }

    private void showBanner(String msg, boolean isError) {
        if (statusBannerLabel == null) return;
        statusBannerLabel.setText(msg);
        statusBannerLabel.getStyleClass().removeAll("notif-banner-error", "notif-banner-success");
        statusBannerLabel.getStyleClass().add(isError ? "notif-banner-error" : "notif-banner-success");
        statusBannerLabel.setVisible(true);
        statusBannerLabel.setManaged(true);
    }

    private void hideBanner() {
        if (statusBannerLabel != null) {
            statusBannerLabel.setVisible(false);
            statusBannerLabel.setManaged(false);
        }
    }

    private void showComposeFeedback(String msg, boolean isError) {
        if (composeFeedbackLabel == null) return;
        composeFeedbackLabel.setText(msg);
        composeFeedbackLabel.setStyle(isError
                ? "-fx-text-fill: #DC2626; -fx-font-size: 12px; -fx-font-weight: bold;"
                : "-fx-text-fill: #059669; -fx-font-size: 12px; -fx-font-weight: bold;");
        composeFeedbackLabel.setVisible(true);
        composeFeedbackLabel.setManaged(true);
    }

    private void hideComposeFeedback() {
        if (composeFeedbackLabel != null) {
            composeFeedbackLabel.setVisible(false);
            composeFeedbackLabel.setManaged(false);
        }
    }

    private String safe(String v) {
        return v == null ? "" : v.trim();
    }

    private String fallback(String v, String alt) {
        return (v == null || v.isBlank()) ? alt : v.trim();
    }

    private String safeMessage(Throwable t) {
        return t != null && t.getMessage() != null && !t.getMessage().isBlank()
                ? t.getMessage()
                : "Neočekivana greška.";
    }
}
