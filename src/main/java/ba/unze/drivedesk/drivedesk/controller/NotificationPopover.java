package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.model.Notification;
import ba.unze.drivedesk.drivedesk.model.NotificationType;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.service.NotificationService;
import ba.unze.drivedesk.drivedesk.service.ThemeManager;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.util.Duration;

import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntConsumer;

/** Compact notification inbox anchored below a dashboard bell. */
final class NotificationPopover {
    private static final int VISIBLE_COUNT = 5;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd.MM. HH:mm");

    private NotificationPopover() { }

    static void show(Node anchor,
                     User user,
                     NotificationService service,
                     Runnable composeAction,
                     Runnable viewAllAction,
                     IntConsumer unreadChanged) {
        if (anchor == null || user == null || !user.isActive()) return;

        Popup popup = new Popup();
        popup.setAutoFix(true);
        popup.setAutoHide(true);
        popup.setHideOnEscape(true);

        Label unreadLabel = new Label();
        unreadLabel.getStyleClass().add("notif-popover-count");
        Button markAll = new Button("Označi sve kao pročitano");
        markAll.getStyleClass().add("notif-popover-mark-all");
        VBox list = new VBox(7);
        list.getStyleClass().add("notif-popover-list");
        Runnable[] refreshReference = new Runnable[1];

        Runnable refresh = () -> {
            try {
                List<Notification> latest = service.getInbox(user.getUserId()).stream()
                        .sorted(Comparator.comparing(Notification::getCreatedAt,
                                Comparator.nullsLast(Comparator.reverseOrder())))
                        .limit(VISIBLE_COUNT)
                        .toList();
                int unread = service.getUnreadCount(user.getUserId());
                unreadLabel.setText(unread + (unread == 1 ? " nepročitana" : " nepročitanih"));
                markAll.setDisable(unread == 0);
                if (unreadChanged != null) unreadChanged.accept(unread);
                list.getChildren().clear();
                if (latest.isEmpty()) {
                    Label empty = new Label("Trenutno nema obavijesti.");
                    empty.getStyleClass().add("notif-popover-empty");
                    list.getChildren().add(empty);
                } else {
                    for (Notification notification : latest) {
                        list.getChildren().add(buildRow(notification, user, service,
                                () -> refreshReference[0].run()));
                    }
                }
            } catch (RuntimeException ex) {
                list.getChildren().setAll(new Label("Obavijesti trenutno nisu dostupne."));
                unreadLabel.setText("—");
                markAll.setDisable(true);
            }
        };
        refreshReference[0] = refresh;

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Obavijesti");
        title.getStyleClass().add("notif-popover-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        header.getChildren().addAll(title, unreadLabel, spacer, markAll);
        markAll.setOnAction(event -> {
            try {
                service.markAllRead(user.getUserId());
            } catch (RuntimeException ignored) {
                // The next refresh shows the current database state.
            }
            refresh.run();
        });

        Button compose = new Button("+ Napiši obavijest");
        compose.getStyleClass().add("notif-popover-compose");
        compose.setOnAction(event -> {
            popup.hide();
            composeAction.run();
        });
        Button viewAll = new Button("Pročitaj sve obavijesti");
        viewAll.getStyleClass().add("notif-popover-view-all");
        viewAll.setOnAction(event -> {
            popup.hide();
            viewAllAction.run();
        });
        HBox actions = new HBox(8, compose, viewAll);
        actions.setAlignment(Pos.CENTER);

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.getStyleClass().add("notif-popover-scroll");

        VBox card = new VBox(10, header, scroll, actions);
        card.getStyleClass().add("notif-popover-card");
        card.setPrefWidth(390);
        card.setMaxHeight(470);
        String css = NotificationPopover.class.getResource("/ba/unze/drivedesk/drivedesk/css/obavijesti.css").toExternalForm();
        card.getStylesheets().add(css);
        popup.getContent().add(card);
        refresh.run();

        Bounds bounds = anchor.localToScreen(anchor.getBoundsInLocal());
        if (bounds == null) return;
        popup.show(anchor, bounds.getMaxX() - card.getPrefWidth(), bounds.getMaxY() + 8);
        ThemeManager.install(popup.getScene());
        card.setOpacity(0);
        card.setScaleX(0.97);
        card.setScaleY(0.97);
        FadeTransition fade = new FadeTransition(Duration.millis(150), card);
        fade.setToValue(1);
        ScaleTransition scale = new ScaleTransition(Duration.millis(170), card);
        scale.setToX(1);
        scale.setToY(1);
        scale.setInterpolator(Interpolator.EASE_OUT);
        fade.play();
        scale.play();
    }

    private static Node buildRow(Notification notification,
                                 User user,
                                 NotificationService service,
                                 Runnable refresh) {
        HBox row = new HBox(9);
        row.setAlignment(Pos.TOP_LEFT);
        row.getStyleClass().addAll("notif-popover-row",
                notification.isRead() ? "notif-popover-read" : "notif-popover-unread");

        Label icon = new Label(iconFor(notification.getNotificationType()));
        icon.getStyleClass().add("notif-popover-icon");
        Label title = new Label(safe(notification.getTitle()));
        title.setWrapText(true);
        title.getStyleClass().add("notif-popover-row-title");
        Label message = new Label(shorten(safe(notification.getMessage()), 105));
        message.setWrapText(true);
        message.getStyleClass().add("notif-popover-message");
        Label time = new Label(notification.getCreatedAt() == null ? "" : notification.getCreatedAt().format(TIME_FORMAT));
        time.getStyleClass().add("notif-popover-time");
        VBox text = new VBox(3, title, message, time);
        HBox.setHgrow(text, Priority.ALWAYS);
        row.getChildren().addAll(icon, text);
        if (!notification.isRead()) {
            row.setOnMouseClicked(event -> {
                try {
                    service.markRead(notification.getNotificationId(), user.getUserId());
                    refresh.run();
                } catch (RuntimeException ignored) {
                    // Leave the row unread when persistence fails.
                }
            });
        }
        return row;
    }

    private static String iconFor(NotificationType type) {
        if (type == NotificationType.CANDIDATE_ASSIGNED || type == NotificationType.CANDIDATE_REASSIGNED) return "↗";
        if (type == NotificationType.TRAINING_UPDATE) return "✓";
        if (type == NotificationType.SYSTEM) return "i";
        return "✉";
    }

    private static String shorten(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max - 1).trim() + "…";
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }
}
