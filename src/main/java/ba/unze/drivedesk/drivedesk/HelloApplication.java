
package ba.unze.drivedesk.drivedesk;

import javafx.application.Application;
import javafx.application.HostServices;
import javafx.fxml.FXMLLoader;
import javafx.animation.Interpolator;
import javafx.animation.ScaleTransition;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.nio.file.Path;

public class HelloApplication extends Application {

    private static HostServices appHostServices;

    /** Adds consistent tactile feedback without replacing a control's action handlers. */
    public static void enhanceButtons(Parent root) {
        if (root == null) return;
        for (Node node : root.lookupAll(".button")) {
            if (!(node instanceof Button button) || Boolean.TRUE.equals(button.getProperties().get("drivedesk-enhanced"))) continue;
            button.getProperties().put("drivedesk-enhanced", true);
            button.addEventFilter(MouseEvent.MOUSE_ENTERED, event -> {
                button.getProperties().put("drivedesk-hovered", true);
                scaleButton(button, button.isPressed() ? 0.96 : 1.03);
            });
            button.addEventFilter(MouseEvent.MOUSE_EXITED, event -> {
                button.getProperties().put("drivedesk-hovered", false);
                scaleButton(button, 1.0);
            });
            button.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> scaleButton(button, 0.96));
            button.addEventFilter(MouseEvent.MOUSE_RELEASED, event -> scaleButton(button,
                    Boolean.TRUE.equals(button.getProperties().get("drivedesk-hovered")) ? 1.03 : 1.0));
        }
    }

    private static void scaleButton(Node button, double scale) {
        ScaleTransition transition = new ScaleTransition(Duration.millis(105), button);
        transition.setToX(scale);
        transition.setToY(scale);
        transition.setInterpolator(Interpolator.EASE_OUT);
        transition.play();
    }

    public static void openExternalFile(Path path) {
        if (appHostServices != null && path != null) {
            appHostServices.showDocument(path.toUri().toString());
        }
    }

    @Override
    public void start(Stage stage) throws IOException {
        appHostServices = getHostServices();

        Thread seedThread = new Thread(() -> {
            try {
                new ba.unze.drivedesk.drivedesk.service.DocumentService().seedSystemDocumentsIfMissing();
            } catch (Exception ignored) {
            }
        }, "drivedesk-seed-documents");
        seedThread.setDaemon(true);
        seedThread.start();

        FXMLLoader fxmlLoader = new FXMLLoader(
                HelloApplication.class.getResource(
                        "/ba/unze/drivedesk/drivedesk/login.fxml"
                )
        );

        Scene scene = new Scene(fxmlLoader.load(), 1200, 750);

        stage.setTitle("DriveDesk - Prijava");
        stage.setMinWidth(1000);
        stage.setMinHeight(650);
        stage.setScene(scene);
        stage.setMaximized(true);
        stage.show();
    }
}
