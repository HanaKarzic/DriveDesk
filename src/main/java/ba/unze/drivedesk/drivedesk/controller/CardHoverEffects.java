package ba.unze.drivedesk.drivedesk.controller;

import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.util.Duration;

/** Idempotent tactile hover and press motion shared by screens in both panels. */
final class CardHoverEffects {
    private static final Object INSTALLED = new Object();
    private CardHoverEffects() { }

    static void install(Node node) {
        if (node == null) return;
        if (node instanceof Button button) installButton(button);
        else if (isCard(node)) installCard(node);
        if (node instanceof Parent parent) for (Node child : parent.getChildrenUnmodifiable()) install(child);
    }

    private static boolean isCard(Node node) {
        return node.getStyleClass().stream().anyMatch(name -> name.endsWith("card")
                || name.endsWith("-card") || name.endsWith("-panel") || name.endsWith("-hero")
                || name.equals("doc-row") || name.equals("candidate-item") || name.equals("fleet-kpi"));
    }

    private static void installCard(Node node) {
        if (node.getOnMouseEntered() != null) return;
        if (node.getProperties().putIfAbsent(INSTALLED, Boolean.TRUE) != null) return;
        node.addEventHandler(javafx.scene.input.MouseEvent.MOUSE_ENTERED, event -> animate(node, 1.012, -2));
        node.addEventHandler(javafx.scene.input.MouseEvent.MOUSE_EXITED, event -> animate(node, 1.0, 0));
    }

    private static void installButton(Button button) {
        if (button.getOnMouseEntered() != null) return;
        Object key = CardHoverEffects.class.getName() + ".button";
        if (button.getProperties().putIfAbsent(key, Boolean.TRUE) != null) return;
        button.addEventHandler(javafx.scene.input.MouseEvent.MOUSE_ENTERED, event -> animate(button, 1.03, 0));
        button.addEventHandler(javafx.scene.input.MouseEvent.MOUSE_EXITED, event -> animate(button, 1.0, 0));
        button.addEventHandler(javafx.scene.input.MouseEvent.MOUSE_PRESSED, event -> animate(button, 0.96, 0));
        button.addEventHandler(javafx.scene.input.MouseEvent.MOUSE_RELEASED, event -> animate(button, button.isHover() ? 1.03 : 1.0, 0));
    }

    private static void animate(Node node, double scale, double lift) {
        ScaleTransition grow = new ScaleTransition(Duration.millis(150), node);
        grow.setToX(scale); grow.setToY(scale); grow.setInterpolator(Interpolator.EASE_OUT);
        TranslateTransition rise = new TranslateTransition(Duration.millis(150), node);
        rise.setToY(lift); rise.setInterpolator(Interpolator.EASE_OUT);
        new ParallelTransition(grow, rise).play();
    }

    public static void attach(javafx.scene.Node node) { if (node != null) {  } }
}