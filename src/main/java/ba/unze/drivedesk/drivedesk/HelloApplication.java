
package ba.unze.drivedesk.drivedesk;

import javafx.application.Application;
import javafx.application.HostServices;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import ba.unze.drivedesk.drivedesk.service.ThemeManager;

import java.io.IOException;
import java.nio.file.Path;

public class HelloApplication extends Application {

    private static HostServices appHostServices;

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
        ThemeManager.install(scene);

        stage.setTitle("DriveDesk - Prijava");
        stage.setMinWidth(1000);
        stage.setMinHeight(650);
        stage.setScene(scene);
        stage.setMaximized(true);
        stage.show();
    }
}
