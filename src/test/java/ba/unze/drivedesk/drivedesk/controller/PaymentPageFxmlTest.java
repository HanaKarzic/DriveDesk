package ba.unze.drivedesk.drivedesk.controller;

import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentPageFxmlTest {

    @Test
    void loadsPaymentsPageWithItsController() throws Exception {
        CountDownLatch toolkitReady = new CountDownLatch(1);
        Platform.startup(toolkitReady::countDown);
        assertTrue(toolkitReady.await(10, TimeUnit.SECONDS));

        try {
            FutureTask<PaymentController> loadPage = new FutureTask<>(() -> {
                FXMLLoader loader = new FXMLLoader(
                        getClass().getResource("/ba/unze/drivedesk/drivedesk/uplate.fxml"));
                Parent page = loader.load();
                assertNotNull(page);
                return loader.getController();
            });
            Platform.runLater(loadPage);

            assertInstanceOf(PaymentController.class, loadPage.get(15, TimeUnit.SECONDS));
        } finally {
            Platform.exit();
        }
    }
}