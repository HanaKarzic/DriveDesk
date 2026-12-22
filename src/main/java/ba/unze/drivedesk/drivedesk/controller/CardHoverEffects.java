package ba.unze.drivedesk.drivedesk.controller;

import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.util.Duration;

final class CardHoverEffects {
    private CardHoverEffects() {}

    static void attach(Node card) {
        if (card == null) return;
        ParallelTransition[] current = new ParallelTransition[1];
        card.setOnMouseEntered(event -> {
            card.getStyleClass().add("card-lift-hover");
            current[0] = animate(card, current[0], -4, 1.015);
        });
        card.setOnMouseExited(event -> {
            card.getStyleClass().remove("card-lift-hover");
            current[0] = animate(card, current[0], 0, 1);
        });
    }

    private static ParallelTransition animate(Node card, ParallelTransition previous,
                                               double liftY, double scaleTo) {
        if (previous != null) previous.stop();
        TranslateTransition lift = new TranslateTransition(Duration.millis(170), card);
        lift.setToY(liftY);
        lift.setInterpolator(Interpolator.EASE_OUT);
        ScaleTransition scale = new ScaleTransition(Duration.millis(170), card);
        scale.setToX(scaleTo);
        scale.setToY(scaleTo);
        scale.setInterpolator(Interpolator.EASE_OUT);
        ParallelTransition animation = new ParallelTransition(lift, scale);
        animation.play();
        return animation;
    }
}
