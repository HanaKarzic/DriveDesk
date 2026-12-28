package ba.unze.drivedesk.drivedesk.controller;

import javafx.fxml.FXML;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.time.format.DateTimeFormatter;
import java.util.List;

/** Applies the shared animated header decoration to the instructor lesson page. */
public class InstructorLessonsViewController {
    @FXML private StackPane lessonPageRoot;
    @FXML private VBox lessonsPage;
    @FXML private StackPane lessonsHero;
    @FXML private StackPane lessonOverlay;
    @FXML private Region lessonBackdrop;
    @FXML private VBox lessonDrawer;
    @FXML private InstructorLessonDialogController lessonDialogController;
    @FXML private VBox demoLessonsTable;
    @FXML private Label demoLessonsCount;
    @FXML private StackPane todayStatCard;
    @FXML private Pane todayDecorPane;
    @FXML private Circle todayMovingCircle;
    @FXML private Pane weekDecorPane;
    @FXML private Pane heldDecorPane;
    @FXML private Pane cancelledDecorPane;
    private Timeline todayCircleTimeline;

    @FXML
    private void initialize() {
        DashboardController.addHeaderDecoration(lessonsHero);
        clipDecorations(todayDecorPane, weekDecorPane, heldDecorPane, cancelledDecorPane);
        animateTodayCardCircle();
        lessonDialogController.setOnClose(this::closeLessonDialog);
        lessonDialogController.setOnSaved(this::appendDemoLesson);
        lessonBackdrop.setStyle("-fx-background-color: rgba(16, 16, 40, 0.50);");
        playEntranceAnimation();
    }

    private void clipDecorations(Pane... panes) {
        for (Pane pane : panes) {
            if (pane == null) continue;
            Rectangle clip = new Rectangle();
            clip.widthProperty().bind(pane.widthProperty());
            clip.heightProperty().bind(pane.heightProperty());
            clip.setArcWidth(28);
            clip.setArcHeight(28);
            pane.setClip(clip);
            Runnable positionCircles = () -> {
                for (Node node : pane.getChildren()) {
                    if (!(node instanceof Circle circle)) continue;
                    double radius = circle.getRadius();
                    double centerX = radius >= 45 ? pane.getWidth() * 0.60
                            : radius >= 33 ? pane.getWidth() * 0.78 : pane.getWidth() * 0.82;
                    double centerY = radius >= 45 ? pane.getHeight() * 0.48
                            : radius >= 33 ? pane.getHeight() * 0.48 : pane.getHeight() * 0.72;
                    circle.setLayoutX(Math.max(0, centerX - radius));
                    circle.setLayoutY(Math.max(0, centerY - radius));
                }
            };
            pane.widthProperty().addListener((observable, oldValue, newValue) -> positionCircles.run());
            pane.heightProperty().addListener((observable, oldValue, newValue) -> positionCircles.run());
            positionCircles.run();
        }
    }

    private void animateTodayCardCircle() {
        if (todayStatCard == null || todayMovingCircle == null) return;
        todayCircleTimeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(todayMovingCircle.translateXProperty(), -8.0, Interpolator.EASE_BOTH),
                        new KeyValue(todayMovingCircle.opacityProperty(), 0.45, Interpolator.EASE_BOTH)),
                new KeyFrame(Duration.seconds(4.5),
                        new KeyValue(todayMovingCircle.translateXProperty(), 14.0, Interpolator.EASE_BOTH),
                        new KeyValue(todayMovingCircle.opacityProperty(), 0.85, Interpolator.EASE_BOTH)));
        todayCircleTimeline.setAutoReverse(true);
        todayCircleTimeline.setCycleCount(Timeline.INDEFINITE);
        todayStatCard.sceneProperty().addListener((observable, previous, current) -> {
            if (current == null) todayCircleTimeline.stop();
            else todayCircleTimeline.play();
        });
        if (todayStatCard.getScene() != null) todayCircleTimeline.play();
    }

    @FXML
    private void openLessonDialog() {
        lessonDialogController.prepareNewLesson();
        lessonOverlay.setManaged(true);
        lessonOverlay.setVisible(true);
        lessonOverlay.setOpacity(0);
        lessonDrawer.setOpacity(1);
        lessonDrawer.setTranslateX(24);
        FadeTransition fade = new FadeTransition(Duration.millis(190), lessonOverlay);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setInterpolator(Interpolator.EASE_OUT);
        TranslateTransition slide = new TranslateTransition(Duration.millis(240), lessonDrawer);
        slide.setFromX(24);
        slide.setToX(0);
        new ParallelTransition(fade, slide).play();
    }

    @FXML
    private void closeLessonDialog() {
        if (lessonOverlay == null) return;
        FadeTransition fade = new FadeTransition(Duration.millis(150), lessonOverlay);
        fade.setFromValue(lessonOverlay.getOpacity());
        fade.setToValue(0);
        fade.setInterpolator(Interpolator.EASE_IN);
        TranslateTransition slide = new TranslateTransition(Duration.millis(170), lessonDrawer);
        slide.setToX(24);
        slide.setInterpolator(Interpolator.EASE_IN);
        ParallelTransition close = new ParallelTransition(fade, slide);
        close.setOnFinished(event -> {
            lessonOverlay.setVisible(false);
            lessonOverlay.setManaged(false);
            lessonDrawer.setTranslateX(0);
            lessonOverlay.setOpacity(1);
        });
        close.play();
    }

    private void appendDemoLesson(InstructorLessonDialogController.LessonDraft draft) {
        GridPane row = new GridPane();
        row.getStyleClass().add("demo-table-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setHgap(10);
        row.setMinHeight(54);
        row.setPrefHeight(54);
        row.setPadding(new javafx.geometry.Insets(5, 15, 5, 15));
        double[] widths = {12, 23, 11, 13, 10, 10, 11, 10};
        for (double width : widths) {
            ColumnConstraints constraint = new ColumnConstraints();
            constraint.setPercentWidth(width);
            row.getColumnConstraints().add(constraint);
        }
        addDemoCell(row, draft.date().format(DateTimeFormatter.ofPattern("dd.MM.")), 0);
        HBox candidate = new HBox(8);
        candidate.setAlignment(Pos.CENTER_LEFT);
        candidate.getStyleClass().add("demo-candidate-cell");
        StackPane avatar = new StackPane(new Label(initials(draft.candidate())));
        avatar.getStyleClass().addAll("demo-avatar", "avatar-violet");
        candidate.getChildren().addAll(avatar, new Label(draft.candidate()));
        candidate.getChildren().get(1).getStyleClass().add("demo-cell-strong");
        GridPane.setColumnIndex(candidate, 1);
        row.getChildren().add(candidate);
        addDemoCell(row, draft.category(), 2);
        addDemoCell(row, draft.type(), 3);
        addDemoCell(row, draft.time(), 4);
        addDemoCell(row, draft.duration(), 5);
        addDemoCell(row, draft.vehicle(), 6);
        Label status = new Label("Zakazan");
        status.getStyleClass().add("demo-status-booked");
        GridPane.setColumnIndex(status, 7);
        row.getChildren().add(status);
        demoLessonsTable.getChildren().add(1, row);
        long rowCount = demoLessonsTable.getChildren().stream().filter(node -> node instanceof GridPane).count() - 1;
        demoLessonsCount.setText("Demo prikazuje " + rowCount + " primjera");
    }

    private void addDemoCell(GridPane row, String value, int column) {
        Label label = new Label(value);
        GridPane.setColumnIndex(label, column);
        row.getChildren().add(label);
    }

    private String initials(String name) {
        return java.util.Arrays.stream(name.trim().split("\\s+"))
                .filter(part -> !part.isBlank()).limit(2)
                .map(part -> part.substring(0, 1).toUpperCase(java.util.Locale.ROOT))
                .collect(java.util.stream.Collectors.joining());
    }

    private void playEntranceAnimation() {
        if (lessonsPage == null) return;
        List<Node> nodes = List.copyOf(lessonsPage.getChildren());
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            node.setOpacity(0);
            node.setTranslateY(16);
            FadeTransition fade = new FadeTransition(Duration.millis(280), node);
            fade.setToValue(1);
            fade.setInterpolator(Interpolator.EASE_OUT);
            TranslateTransition slide = new TranslateTransition(Duration.millis(280), node);
            slide.setToY(0);
            slide.setInterpolator(Interpolator.EASE_OUT);
            ParallelTransition entrance = new ParallelTransition(fade, slide);
            entrance.setDelay(Duration.millis(i * 50L));
            entrance.play();
        }
    }
}
