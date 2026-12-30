package ba.unze.drivedesk.drivedesk.controller;

import ba.unze.drivedesk.drivedesk.dao.DAOException;
import ba.unze.drivedesk.drivedesk.dao.InstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLInstructorDAO;
import ba.unze.drivedesk.drivedesk.dao.MySQLVehicleDAO;
import ba.unze.drivedesk.drivedesk.dao.VehicleDAO;
import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Vehicle;
import ba.unze.drivedesk.drivedesk.service.ThemeManager;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class FleetController {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy.");
    private record InstructorEntry(Integer id, String name) { @Override public String toString() { return name; } }
    private final VehicleDAO vehicleDAO = new MySQLVehicleDAO();
    private final InstructorDAO instructorDAO = new MySQLInstructorDAO();
    @FXML private TableView<Vehicle> vehicleTable;
    @FXML private TableColumn<Vehicle, Vehicle> vehicleColumn, plateColumn;
    @FXML private TableColumn<Vehicle, String> instructorColumn, mileageColumn;
    @FXML private TableColumn<Vehicle, Vehicle> registrationColumn, technicalColumn, serviceColumn;
    @FXML private Label totalLabel, activeLabel, serviceLabel, registrationLabel, statusLabel;
    private List<Vehicle> vehicles = List.of();
    private boolean databaseUnavailable = false;

    @FXML private void initialize() {
        vehicleColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        vehicleColumn.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Vehicle v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setGraphic(null); return; }
                Label title = new Label(v.getDisplayName() + " (" + v.getYear() + ")");
                title.getStyleClass().add("fleet-cell-title");
                Label meta = new Label(v.getFuelTransmission());
                meta.getStyleClass().add("fleet-cell-meta");
                VBox box = new VBox(2, title, meta);
                box.setAlignment(Pos.CENTER_LEFT);
                setText(null); setGraphic(box);
            }
        });

        plateColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        plateColumn.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Vehicle v, boolean empty) {
                super.updateItem(v, empty);
                if (empty || v == null) { setText(null); setGraphic(null); return; }
                Label plate = new Label(safe(v.getPlate()));
                plate.getStyleClass().add("fleet-cell-title");
                Label cat = new Label("Kat. " + v.getCategory());
                cat.getStyleClass().add("fleet-cat-chip");
                HBox box = new HBox(6, plate, cat);
                box.setAlignment(Pos.CENTER_LEFT);
                setText(null); setGraphic(box);
            }
        });

        instructorColumn.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getInstructorName() == null || c.getValue().getInstructorName().isBlank()
                        ? "Nedodijeljeno"
                        : c.getValue().getInstructorName()));
        mileageColumn.setCellValueFactory(c -> new SimpleStringProperty(formatKilometers(c.getValue().getMileage())));

        registrationColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        registrationColumn.setCellFactory(column -> new TableCell<>() {
            @Override protected void updateItem(Vehicle row, boolean empty) {
                super.updateItem(row, empty);
                if (empty || row == null) { setText(null); setGraphic(null); return; }
                long days = row.getRegistrationDaysLeft();
                String text = formatExpiryBadge(row.getRegistrationExpiry(), days);
                String statusClass = expiryClass(row.getRegistrationExpiry(), days);
                Label badge = new Label(text);
                badge.getStyleClass().setAll("fleet-pill", statusClass);
                badge.setTooltip(new Tooltip(row.getRegistrationExpiry() == null ? "Registracija nije unesena"
                        : "Važi do: " + row.getRegistrationExpiry().format(DATE_FORMAT)));
                setText(null); setGraphic(badge);
            }
        });

        technicalColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        technicalColumn.setCellFactory(column -> new TableCell<>() {
            @Override protected void updateItem(Vehicle row, boolean empty) {
                super.updateItem(row, empty);
                if (empty || row == null) { setText(null); setGraphic(null); return; }
                LocalDate tech = row.getTechnicalInspectionExpiry();
                long days = tech == null ? Long.MAX_VALUE : java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), tech);
                Label badge = new Label(formatExpiryBadge(tech, days));
                badge.getStyleClass().setAll("fleet-pill", expiryClass(tech, days));
                badge.setTooltip(new Tooltip(tech == null ? "Tehnički pregled nije unesen" : "Važi do: " + tech.format(DATE_FORMAT)));
                setText(null); setGraphic(badge);
            }
        });

        serviceColumn.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        serviceColumn.setCellFactory(column -> new TableCell<>() {
            @Override protected void updateItem(Vehicle row, boolean empty) {
                super.updateItem(row, empty);
                if (empty || row == null) { setText(null); setGraphic(null); return; }
                boolean inService = row.isInService() || row.isServiceDue();
                Label badge = new Label(row.isInService() ? "Na servisu" : row.isServiceDue() ? "Servis dospio" : "Aktivno");
                badge.getStyleClass().setAll("fleet-pill", inService ? "fleet-pill-warning" : "fleet-pill-ok");
                badge.setTooltip(new Tooltip("Pređeno od zadnjeg servisa: " + formatKilometers(row.getKilometersSinceService())));
                setText(null); setGraphic(badge);
            }
        });

        refresh();
    }

    @FXML private void addVehicle() { editVehicle(null); }
    @FXML private void editSelectedVehicle() { Vehicle selected = vehicleTable.getSelectionModel().getSelectedItem(); if (selected != null) editVehicle(selected); }
    private void editVehicle(Vehicle original) {
        if (databaseUnavailable) {
            statusLabel.setText("Povežite bazu podataka za dodavanje/izmjenu vozila.");
            return;
        }
        Dialog<Vehicle> dialog = new Dialog<>(); dialog.setTitle(original == null ? "Dodaj vozilo" : "Uredi vozilo");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK);
        applyDialogTheme(dialog);
        TextField make = new TextField(original == null ? "" : safe(original.getMake()));
        TextField model = new TextField(original == null ? "" : safe(original.getModel()));
        TextField plate = new TextField(original == null ? "" : safe(original.getPlate()));
        TextField year = new TextField(original == null ? "2022" : String.valueOf(original.getYear()));
        TextField category = new TextField(original == null ? "B" : safe(original.getCategory()));
        TextField fuel = new TextField(original == null ? "Dizel · Manuelni" : safe(original.getFuelTransmission()));
        TextField mileage = new TextField(original == null ? "0" : String.valueOf(original.getMileage()));
        year.setTextFormatter(new TextFormatter<String>(change -> change.getControlNewText().matches("\\d{0,4}") ? change : null));
        mileage.setTextFormatter(new TextFormatter<String>(change -> change.getControlNewText().matches("\\d{0,9}") ? change : null));
        DatePicker registration = new DatePicker(original == null ? LocalDate.now().plusYears(1) : original.getRegistrationExpiry());
        DatePicker technical = new DatePicker(original == null ? LocalDate.now().plusYears(1) : original.getTechnicalInspectionExpiry());
        ComboBox<String> statusCombo = new ComboBox<>();
        statusCombo.getItems().addAll("Aktivno", "Na servisu");
        statusCombo.setValue(original != null && original.isInService() ? "Na servisu" : "Aktivno");
        ComboBox<InstructorEntry> instructor = new ComboBox<>();
        instructor.getItems().add(new InstructorEntry(null, "Nedodijeljeno"));
        try {
            for (Instructor i : instructorDAO.findAll()) instructor.getItems().add(new InstructorEntry(i.getInstructorId(), i.getFirstName() + " " + i.getLastName()));
        } catch (RuntimeException ex) { showError(ex); return; }
        if (original == null || original.getInstructorId() == null) instructor.getSelectionModel().selectFirst();
        else instructor.getItems().stream().filter(i -> original.getInstructorId().equals(i.id())).findFirst().ifPresent(instructor::setValue);
        GridPane grid = new GridPane(); grid.setHgap(10); grid.setVgap(9);
        grid.addRow(0, new Label("Marka"), make);
        grid.addRow(1, new Label("Model"), model);
        grid.addRow(2, new Label("Tablice"), plate);
        grid.addRow(3, new Label("Godište"), year);
        grid.addRow(4, new Label("Kategorija"), category);
        grid.addRow(5, new Label("Pogon / mjenjač"), fuel);
        grid.addRow(6, new Label("Kilometraža"), mileage);
        grid.addRow(7, new Label("Instruktor"), instructor);
        grid.addRow(8, new Label("Registracija do"), registration);
        grid.addRow(9, new Label("Tehnički do"), technical);
        grid.addRow(10, new Label("Status"), statusCombo);
        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) return null;
            if (make.getText().isBlank() || model.getText().isBlank() || plate.getText().isBlank()
                    || year.getText().isBlank() || mileage.getText().isBlank()) {
                statusLabel.setText("Marka, model, tablice, godište i kilometraža su obavezni.");
                return null;
            }
            int parsedYear = Integer.parseInt(year.getText().trim());
            int parsedMileage = Integer.parseInt(mileage.getText().trim());
            if (parsedYear < 1900 || parsedYear > LocalDate.now().getYear() + 1
                    || (original != null && parsedMileage < original.getMileage())) {
                statusLabel.setText("Provjerite godište i kilometražu; kilometraža ne smije opadati.");
                return null;
            }
            Vehicle v = new Vehicle();
            if (original != null) {
                v.setVehicleId(original.getVehicleId());
                v.setLastServiceMileage(original.getLastServiceMileage());
                v.setLastServiceDate(original.getLastServiceDate());
                v.setLastServiceType(original.getLastServiceType());
            }
            v.setMake(make.getText().trim()); v.setModel(model.getText().trim()); v.setPlate(plate.getText().trim().toUpperCase());
            v.setYear(Integer.parseInt(year.getText().trim()));
            v.setCategory(category.getText().isBlank() ? "B" : category.getText().trim().toUpperCase());
            v.setFuelTransmission(fuel.getText().isBlank() ? "Dizel · Manuelni" : fuel.getText().trim());
            v.setMileage(Integer.parseInt(mileage.getText().trim()));
            v.setInstructorId(instructor.getValue() == null ? null : instructor.getValue().id());
            v.setRegistrationExpiry(registration.getValue());
            v.setTechnicalInspectionExpiry(technical.getValue());
            v.setServiceStatus("Na servisu".equals(statusCombo.getValue()) ? "NA_SERVISU" : "AKTIVNO");
            if (original == null) v.setLastServiceMileage(v.getMileage());
            return v;
        });
        Optional<Vehicle> result = dialog.showAndWait();
        result.ifPresent(v -> { try { if (original == null) vehicleDAO.insert(v); else if (!vehicleDAO.update(v)) { statusLabel.setText("Vozilo nije ažurirano."); return; } refresh(); } catch (RuntimeException ex) { showError(ex); } });
    }

    @FXML private void deleteSelectedVehicle() {
        Vehicle selected = selected(); if (selected == null || databaseUnavailable) return;
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Obrisati vozilo " + selected + "?", ButtonType.CANCEL, ButtonType.OK);
        applyDialogTheme(alert);
        if (alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) { try { if (!vehicleDAO.delete(selected.getVehicleId())) { statusLabel.setText("Vozilo nije obrisano."); return; } refresh(); } catch (RuntimeException ex) { showError(ex); } }
    }
    @FXML private void updateMileage() {
        Vehicle v = selected(); if (v == null || databaseUnavailable) return;
        TextInputDialog dialog = new TextInputDialog(String.valueOf(v.getMileage())); dialog.setTitle("Ažuriraj kilometražu"); dialog.setHeaderText(v.toString()); dialog.setContentText("Trenutna kilometraža:");
        applyDialogTheme(dialog);
        dialog.showAndWait().ifPresent(value -> {
            try {
                int mileage = Integer.parseInt(value.trim());
                if (mileage < v.getMileage()) {
                    statusLabel.setText("Nova kilometraža ne može biti manja od postojeće.");
                    return;
                }
                if (!vehicleDAO.updateMileage(v.getVehicleId(), mileage)) {
                    statusLabel.setText("Kilometraža nije ažurirana. Provjerite unos i stanje vozila.");
                    return;
                }
                refresh();
            } catch (RuntimeException ex) { showError(ex); }
        });
    }
    @FXML private void recordService() {
        Vehicle v = selected();
        if (v == null || databaseUnavailable) return;
        ChoiceDialog<String> dialog = new ChoiceDialog<>("Mali servis", "Mali servis", "Veliki servis");
        applyDialogTheme(dialog);
        dialog.setTitle("Evidentiraj servis");
        dialog.setHeaderText(v.getDisplayName() + " · " + v.getPlate());
        dialog.setContentText("Vrsta obavljenog servisa:");
        dialog.showAndWait().ifPresent(type -> {
            try {
                if (!vehicleDAO.markService(v.getVehicleId(), "Veliki servis".equals(type) ? "VELIKI" : "MALI")) { statusLabel.setText("Servis nije evidentiran."); return; }
                refresh();
            } catch (RuntimeException ex) { showError(ex); }
        });
    }
    @FXML private void renewRegistration() {
        Vehicle v = selected(); if (v == null || databaseUnavailable) return;
        DatePicker picker = new DatePicker(v.getRegistrationExpiry()); Dialog<LocalDate> dialog = new Dialog<>(); dialog.setTitle("Produži registraciju"); dialog.getDialogPane().getButtonTypes().addAll(ButtonType.CANCEL, ButtonType.OK); dialog.getDialogPane().setContent(picker); applyDialogTheme(dialog); dialog.setResultConverter(b -> b == ButtonType.OK ? picker.getValue() : null); dialog.showAndWait().ifPresent(date -> {
            if (date == null || !date.isAfter(LocalDate.now())) {
                statusLabel.setText("Datum registracije mora biti u budućnosti.");
                return;
            }
            try { if (!vehicleDAO.renewRegistration(v.getVehicleId(), date)) { statusLabel.setText("Registracija nije ažurirana."); return; } refresh(); }
            catch (RuntimeException ex) { showError(ex); }
        });
    }
    private Vehicle selected() { Vehicle v = vehicleTable.getSelectionModel().getSelectedItem(); if (v == null) statusLabel.setText("Odaberite vozilo iz tabele."); return v; }

    @FXML
    public void refresh() {
        try {
            vehicles = vehicleDAO.findAll();
            databaseUnavailable = false;
            statusLabel.setText(vehicles.isEmpty() ? "Nema vozila. Dodajte prvo vozilo."
                    : "Podaci osvježeni iz baze (" + vehicles.size() + " vozila).");
        } catch (DAOException ex) {
            vehicles = List.of();
            databaseUnavailable = true;
            statusLabel.setText("Vozni park nije učitan. Provjerite bazu i 20_vehicle_fleet.sql.");
        }
        vehicleTable.getItems().setAll(vehicles);
        long inServiceCount = vehicles.stream().filter(v -> v.isInService() || v.isServiceDue()).count();
        long activeCount = vehicles.size() - inServiceCount;
        long expiringSoon = vehicles.stream().filter(v -> {
            long regDays = v.getRegistrationDaysLeft();
            long techDays = v.getTechnicalInspectionDaysLeft();
            return regDays <= 30 || techDays <= 30;
        }).count();
        if (totalLabel != null) totalLabel.setText(String.valueOf(vehicles.size()));
        if (activeLabel != null) activeLabel.setText(String.valueOf(activeCount));
        if (serviceLabel != null) serviceLabel.setText(String.valueOf(inServiceCount));
        if (registrationLabel != null) registrationLabel.setText(String.valueOf(expiringSoon));
    }

    private String formatExpiryBadge(LocalDate date, long days) {
        if (date == null || days == Long.MAX_VALUE) return "Nije uneseno";
        if (days < 0) return "Isteklo (" + Math.abs(days) + " d.)";
        if (days <= 30) return "Za " + days + " d.";
        return date.format(DATE_FORMAT);
    }

    private String expiryClass(LocalDate date, long days) {
        if (date == null || days == Long.MAX_VALUE) return "fleet-pill-neutral";
        if (days < 0) return "fleet-pill-danger";
        if (days <= 30) return "fleet-pill-warning";
        return "fleet-pill-ok";
    }

    private String formatKilometers(int value) { return String.format(Locale.GERMANY, "%,d km", value); }
    private void applyDialogTheme(Dialog<?> dialog) {
        if (vehicleTable.getScene() != null) dialog.initOwner(vehicleTable.getScene().getWindow());
        dialog.setOnShown(event -> ThemeManager.install(dialog.getDialogPane().getScene()));
    }
    private void showError(RuntimeException ex) { statusLabel.setText(ex.getMessage() == null ? "Operacija nije uspjela." : ex.getMessage()); }
    private String safe(String value) { return value == null ? "" : value; }
}
