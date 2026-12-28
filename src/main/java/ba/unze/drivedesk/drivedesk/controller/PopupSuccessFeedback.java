package ba.unze.drivedesk.drivedesk.controller;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.beans.value.ChangeListener;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.util.Duration;

import java.util.ArrayList;

/** Replays the payment drawer's check, burst and confetti inside the same popup frame. */
public final class PopupSuccessFeedback {
    private static final String[] CONFETTI_COLORS = {
            "#10B981", "#34D399", "#6366F1", "#8B5CF6", "#F59E0B", "#06B6D4"
    };

    private PopupSuccessFeedback() {}

    public static void show(Node anchor, String title, String detail) {
        show(anchor, title, detail, null);
    }

    public static void show(Node anchor, String title, String detail, Runnable onFinished) {
        if (anchor == null || anchor.getScene() == null || anchor.getScene().getWindow() == null) return;
        show(anchor, anchor.getScene().getWindow(), title, detail, onFinished);
    }

    public static void show(Node anchor, Window owner, String title, String detail) {
        show(anchor, owner, title, detail, null);
    }

    public static void show(Node anchor, Window owner, String title, String detail, Runnable onFinished) {
        if (anchor == null || owner == null || owner.getScene() == null) return;
        Node popupFrame = findPopupFrame(anchor);
        VBox success = buildSuccessView(title, detail);
        Runnable restorePopup = popupFrame == null ? null : overlayPopupContents(popupFrame, success);
        if (restorePopup != null) {
            playPaymentAnimation(null, success, () -> {
                if (onFinished == null) {
                    restorePopup.run();
                } else {
                    onFinished.run();
                    PauseTransition restoreDelay = new PauseTransition(Duration.millis(240));
                    restoreDelay.setOnFinished(ignored -> restorePopup.run());
                    restoreDelay.play();
                }
            });
            return;
        }

        Node sceneRoot = owner.getScene().getRoot();
        Bounds sceneBounds = sceneRoot.localToScreen(sceneRoot.getBoundsInLocal());
        if (sceneBounds == null) return;

        double x = sceneBounds.getMinX();
        double y = sceneBounds.getMinY();
        double width = sceneBounds.getWidth();
        double height = sceneBounds.getHeight();
        Stage stage = new Stage(StageStyle.TRANSPARENT);
        stage.initOwner(owner);
        stage.initModality(Modality.NONE);
        stage.setX(x);
        stage.setY(y);
        stage.setWidth(width);
        stage.setHeight(height);

        StackPane overlay = new StackPane();
        overlay.setStyle("-fx-background-color: rgba(20, 18, 59, 0.48);");
        overlay.setOnMouseClicked(event -> stage.close());

        HBox holder = new HBox(success);
        holder.setAlignment(Pos.CENTER_RIGHT);
        holder.setPadding(new Insets(18));
        success.setMinSize(Math.min(460, width - 36), Math.min(380, height - 36));
        success.setPrefSize(Math.min(460, width - 36), Math.min(380, height - 36));
        success.setMaxSize(Math.min(460, width - 36), Math.min(380, height - 36));
        success.setStyle("-fx-background-color: white; -fx-background-radius: 16; -fx-border-color: #E2E8F0; -fx-border-radius: 16; -fx-padding: 34 28; -fx-effect: dropshadow(gaussian, rgba(20,18,59,0.30), 24, 0.12, 0, 8);");
        overlay.getChildren().add(holder);

        Scene scene = new Scene(overlay, width, height);
        scene.setFill(Color.TRANSPARENT);
        stage.setScene(scene);
        stage.show();
        playPaymentAnimation(stage, success, onFinished);
    }

    private static Runnable overlayPopupContents(Node frame, VBox success) {
        if (!(frame instanceof Pane pane)) return null;
        var previousChildren = new ArrayList<>(pane.getChildren());
        var previousOpacity = previousChildren.stream().map(Node::getOpacity).toList();
        var previousMouseTransparency = previousChildren.stream().map(Node::isMouseTransparent).toList();
        previousChildren.forEach(child -> {
            child.setOpacity(0);
            child.setMouseTransparent(true);
        });

        success.setMinSize(0, 0);
        success.setPrefSize(-1, -1);
        success.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        success.setStyle("-fx-background-color: transparent; -fx-padding: 34 28;");
        StackPane layer = new StackPane(success);
        layer.setManaged(false);
        layer.setPickOnBounds(true);
        layer.setStyle("-fx-background-color: transparent;");
        pane.getChildren().add(layer);

        Runnable resizeLayer = () -> {
            Insets insets = pane instanceof Region region ? region.getInsets() : Insets.EMPTY;
            double availableWidth = Math.max(0, pane.getWidth() - insets.getLeft() - insets.getRight());
            double availableHeight = Math.max(0, pane.getHeight() - insets.getTop() - insets.getBottom());
            layer.resizeRelocate(insets.getLeft(), insets.getTop(), availableWidth, availableHeight);
        };
        ChangeListener<Number> resizeListener = (observable, oldValue, newValue) -> resizeLayer.run();
        pane.widthProperty().addListener(resizeListener);
        pane.heightProperty().addListener(resizeListener);
        resizeLayer.run();

        return () -> {
            pane.widthProperty().removeListener(resizeListener);
            pane.heightProperty().removeListener(resizeListener);
            pane.getChildren().remove(layer);
            for (int i = 0; i < previousChildren.size(); i++) {
                previousChildren.get(i).setOpacity(previousOpacity.get(i));
                previousChildren.get(i).setMouseTransparent(previousMouseTransparency.get(i));
            }
        };
    }

    private static VBox buildSuccessView(String title, String detail) {
        VBox success = new VBox(16);
        success.setAlignment(Pos.CENTER);
        success.getStyleClass().add("success-container");

        StackPane animation = new StackPane();
        animation.setMinSize(150, 150);
        animation.setPrefSize(150, 150);
        animation.setMaxSize(150, 150);
        Pane confetti = new Pane();
        confetti.setMinSize(150, 150);
        confetti.setPrefSize(150, 150);
        confetti.setMaxSize(150, 150);
        confetti.setMouseTransparent(true);
        Circle outer = new Circle(46);
        outer.setFill(Color.TRANSPARENT);
        outer.setStroke(Color.web("#34D399"));
        outer.setStrokeWidth(2);
        Circle inner = new Circle(44);
        inner.setFill(Color.TRANSPARENT);
        inner.setStroke(Color.web("#10B981"));
        inner.setStrokeWidth(3);
        StackPane badge = new StackPane();
        badge.setMinSize(88, 88);
        badge.setPrefSize(88, 88);
        badge.setMaxSize(88, 88);
        Circle circle = new Circle(43);
        circle.setFill(Color.web("#059669"));
        circle.setStroke(Color.web("#A7F3D0"));
        circle.setStrokeWidth(3);
        circle.setStyle("-fx-effect: dropshadow(gaussian, rgba(16, 185, 129, 0.55), 24, 0, 0, 4);");
        SVGPath check = new SVGPath();
        check.setContent("M 24 44 L 37 57 L 62 30");
        check.setFill(Color.TRANSPARENT);
        check.setStroke(Color.WHITE);
        check.setStrokeWidth(4.5);
        check.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        check.setStrokeLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
        check.getStrokeDashArray().setAll(120.0);
        check.setStrokeDashOffset(120.0);
        badge.getChildren().addAll(circle, check);
        animation.getChildren().addAll(confetti, outer, inner, badge);

        Label titleLabel = new Label(title == null ? "Uspješno sačuvano!" : title);
        titleLabel.setWrapText(true);
        titleLabel.setAlignment(Pos.CENTER);
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1E1B4B;");
        titleLabel.setOpacity(0);
        Label detailLabel = new Label(detail == null ? "" : detail);
        detailLabel.setWrapText(true);
        detailLabel.setAlignment(Pos.CENTER);
        detailLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #475569; -fx-text-alignment: center;");
        detailLabel.setOpacity(0);
        success.getChildren().addAll(animation, titleLabel, detailLabel);
        success.setUserData(new AnimationParts(confetti, outer, inner, badge, check, titleLabel, detailLabel));
        return success;
    }

    private static void playPaymentAnimation(Stage stage, VBox success, Runnable onFinished) {
        AnimationParts parts = (AnimationParts) success.getUserData();
        parts.badge().setScaleX(0.5);
        parts.badge().setScaleY(0.5);
        prepareBurstRing(parts.innerRing(), 0.55, 0.9);
        prepareBurstRing(parts.outerRing(), 0.5, 0.75);

        ParallelTransition innerBurst = createBurstRingAnimation(parts.innerRing(), 1.68, 520, 40);
        ParallelTransition outerBurst = createBurstRingAnimation(parts.outerRing(), 2.05, 640, 110);
        ParallelTransition confettiBurst = playConfettiBurst(parts.confetti());
        ScaleTransition badgePop = new ScaleTransition(Duration.millis(250), parts.badge());
        badgePop.setToX(1.12);
        badgePop.setToY(1.12);
        badgePop.setInterpolator(Interpolator.EASE_OUT);
        ScaleTransition badgeSettle = new ScaleTransition(Duration.millis(140), parts.badge());
        badgeSettle.setToX(1.0);
        badgeSettle.setToY(1.0);
        badgeSettle.setInterpolator(Interpolator.EASE_OUT);
        Timeline drawCheck = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(parts.check().strokeDashOffsetProperty(), 120.0)),
                new KeyFrame(Duration.millis(360), new KeyValue(parts.check().strokeDashOffsetProperty(), 0.0, Interpolator.EASE_OUT))
        );
        FadeTransition fadeTitle = new FadeTransition(Duration.millis(260), parts.title());
        fadeTitle.setFromValue(0.0);
        fadeTitle.setToValue(1.0);
        FadeTransition fadeDetail = new FadeTransition(Duration.millis(260), parts.detail());
        fadeDetail.setFromValue(0.0);
        fadeDetail.setToValue(1.0);
        PauseTransition hold = new PauseTransition(Duration.millis(950));
        SequentialTransition sequence = new SequentialTransition(
                new ParallelTransition(new SequentialTransition(badgePop, badgeSettle), drawCheck,
                        innerBurst, outerBurst, confettiBurst, fadeTitle, fadeDetail), hold
        );
        sequence.setOnFinished(event -> {
            if (stage != null) stage.close();
            if (onFinished != null) onFinished.run();
        });
        sequence.play();
    }

    private static void prepareBurstRing(Circle ring, double initialScale, double initialOpacity) {
        ring.setScaleX(initialScale);
        ring.setScaleY(initialScale);
        ring.setOpacity(initialOpacity);
    }

    private static ParallelTransition createBurstRingAnimation(Circle ring, double targetScale, long millis, long delayMillis) {
        ScaleTransition expand = new ScaleTransition(Duration.millis(millis), ring);
        expand.setToX(targetScale);
        expand.setToY(targetScale);
        expand.setInterpolator(Interpolator.EASE_OUT);
        FadeTransition fade = new FadeTransition(Duration.millis(millis), ring);
        fade.setFromValue(ring.getOpacity());
        fade.setToValue(0.0);
        fade.setInterpolator(Interpolator.EASE_OUT);
        ParallelTransition burst = new ParallelTransition(expand, fade);
        burst.setDelay(Duration.millis(delayMillis));
        return burst;
    }

    private static ParallelTransition playConfettiBurst(Pane layer) {
        ParallelTransition all = new ParallelTransition();
        layer.getChildren().clear();
        double centerX = 75.0;
        double centerY = 75.0;
        for (int i = 0; i < 12; i++) {
            double angle = (2.0 * Math.PI * i) / 12;
            double distance = i % 2 == 0 ? 62.0 : 50.0;
            Circle dot = new Circle(i % 2 == 0 ? 4.0 : 3.0);
            dot.setFill(Color.web(CONFETTI_COLORS[i % CONFETTI_COLORS.length]));
            dot.setLayoutX(centerX);
            dot.setLayoutY(centerY);
            dot.setOpacity(0.95);
            layer.getChildren().add(dot);
            TranslateTransition move = new TranslateTransition(Duration.millis(560), dot);
            move.setByX(Math.cos(angle) * distance);
            move.setByY(Math.sin(angle) * distance);
            move.setInterpolator(Interpolator.EASE_OUT);
            ScaleTransition scale = new ScaleTransition(Duration.millis(560), dot);
            scale.setFromX(0.4);
            scale.setFromY(0.4);
            scale.setToX(1.1);
            scale.setToY(1.1);
            FadeTransition fade = new FadeTransition(Duration.millis(560), dot);
            fade.setFromValue(0.95);
            fade.setToValue(0.0);
            ParallelTransition particle = new ParallelTransition(move, scale, fade);
            particle.setDelay(Duration.millis(60));
            all.getChildren().add(particle);
        }
        return all;
    }

    private static Node findPopupFrame(Node anchor) {
        for (Node current = anchor; current != null; current = current.getParent()) {
            if (current.getStyleClass().contains("candidate-drawer-content")
                    || current.getStyleClass().contains("lesson-drawer")
                    || current.getStyleClass().contains("drawer-card")
                    || current.getStyleClass().contains("user-form-dialog")
                    || current.getStyleClass().contains("profile-edit-dialog")) {
                return current;
            }
        }
        return null;
    }

    private record AnimationParts(Pane confetti, Circle outerRing, Circle innerRing,
                                  StackPane badge, SVGPath check, Label title, Label detail) {}
}
