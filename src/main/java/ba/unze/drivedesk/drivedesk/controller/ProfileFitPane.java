package ba.unze.drivedesk.drivedesk.controller;

import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.transform.Scale;

/** Fits the profile layout into the available space on smaller windows. */
public class ProfileFitPane extends StackPane {
    private final Scale contentScale = new Scale(1, 1, 0, 0);

    @Override
    protected void layoutChildren() {
        if (getChildren().isEmpty()) return;
        Region content = (Region) getChildren().get(0);
        content.setManaged(false);
        if (!content.getTransforms().contains(contentScale)) {
            content.getTransforms().add(contentScale);
        }
        double width = getWidth();
        double height = getHeight();
        if (width <= 0 || height <= 0) return;
        double scale = Math.min(1, Math.min(width / 1000, height / 610));
        contentScale.setX(scale);
        contentScale.setY(scale);
        content.resizeRelocate(0, 0, width / scale, height / scale);
    }
}
