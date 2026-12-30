package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.User;
import ba.unze.drivedesk.drivedesk.service.UserSession;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Window;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class InstructorScheduleController {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();

    @FXML private Button weeklyReportButton;
    @FXML private Label weekRangeLabel;

    private LocalDate activeWeekStart = LocalDate.now().with(DayOfWeek.MONDAY);

    @FXML
    private void initialize() {
        updateWeekLabel();
    }

    @FXML
    private void previousWeek() {
        activeWeekStart = activeWeekStart.minusWeeks(1);
        updateWeekLabel();
    }

    @FXML
    private void nextWeek() {
        activeWeekStart = activeWeekStart.plusWeeks(1);
        updateWeekLabel();
    }

    @FXML
    private void goToToday() {
        activeWeekStart = LocalDate.now().with(DayOfWeek.MONDAY);
        updateWeekLabel();
    }

    @FXML
    private void openWeeklyInstructorSchedule() {
        Integer preferredId = null;
        String preferredName = "Amila Čehajić";
        User user = UserSession.getCurrentUser();
        if (user != null) {
            try {
                Optional<Instructor> inst = instructorDAO.findByUserId(user.getUserId());
                if (inst.isPresent()) {
                    preferredId = inst.get().getInstructorId();
                    preferredName = (inst.get().getFirstName() + " " + inst.get().getLastName()).trim();
                }
            } catch (RuntimeException ignored) {}
        }
        Window owner = weeklyReportButton != null && weeklyReportButton.getScene() != null
                ? weeklyReportButton.getScene().getWindow()
                : null;
        WeeklyInstructorScheduleDialog.show(owner, activeWeekStart, preferredId, preferredName);
    }

    private void updateWeekLabel() {
        if (weekRangeLabel != null) {
            weekRangeLabel.setText(activeWeekStart.format(DATE_FMT) + " – " + activeWeekStart.plusDays(6).format(DATE_FMT));
        }
    }
}
