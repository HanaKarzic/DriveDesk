package ba.unze.drivedesk.drivedesk.model;

import java.time.LocalDate;

public class Vehicle {
    private int vehicleId;
    private String make;
    private String model;
    private String plate;
    private int year;
    private String category = "B";
    private String fuelTransmission = "Dizel · Manuelni";
    private Integer instructorId;
    private String instructorName;
    private int mileage;
    private int lastServiceMileage;
    private LocalDate lastServiceDate;
    private String lastServiceType = "MALI";
    private LocalDate registrationExpiry;
    private LocalDate technicalInspectionExpiry;
    private String serviceStatus = "AKTIVNO";

    public int getVehicleId() { return vehicleId; }
    public void setVehicleId(int vehicleId) { this.vehicleId = vehicleId; }
    public String getMake() { return make; }
    public void setMake(String make) { this.make = make; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getPlate() { return plate; }
    public void setPlate(String plate) { this.plate = plate; }
    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
    public String getCategory() { return category == null || category.isBlank() ? "B" : category; }
    public void setCategory(String category) { this.category = category; }
    public String getFuelTransmission() { return fuelTransmission == null || fuelTransmission.isBlank() ? "Dizel · Manuelni" : fuelTransmission; }
    public void setFuelTransmission(String fuelTransmission) { this.fuelTransmission = fuelTransmission; }
    public Integer getInstructorId() { return instructorId; }
    public void setInstructorId(Integer instructorId) { this.instructorId = instructorId; }
    public String getInstructorName() { return instructorName; }
    public void setInstructorName(String instructorName) { this.instructorName = instructorName; }
    public int getMileage() { return mileage; }
    public void setMileage(int mileage) { this.mileage = mileage; }
    public int getLastServiceMileage() { return lastServiceMileage; }
    public void setLastServiceMileage(int lastServiceMileage) { this.lastServiceMileage = lastServiceMileage; }
    public LocalDate getLastServiceDate() { return lastServiceDate; }
    public void setLastServiceDate(LocalDate lastServiceDate) { this.lastServiceDate = lastServiceDate; }
    public String getLastServiceType() { return lastServiceType == null ? "MALI" : lastServiceType; }
    public void setLastServiceType(String lastServiceType) { this.lastServiceType = lastServiceType; }
    public LocalDate getRegistrationExpiry() { return registrationExpiry; }
    public void setRegistrationExpiry(LocalDate registrationExpiry) { this.registrationExpiry = registrationExpiry; }
    public LocalDate getTechnicalInspectionExpiry() { return technicalInspectionExpiry; }
    public void setTechnicalInspectionExpiry(LocalDate technicalInspectionExpiry) { this.technicalInspectionExpiry = technicalInspectionExpiry; }
    public String getServiceStatus() { return serviceStatus == null || serviceStatus.isBlank() ? "AKTIVNO" : serviceStatus; }
    public void setServiceStatus(String serviceStatus) { this.serviceStatus = serviceStatus; }
    public boolean isInService() { return "NA_SERVISU".equalsIgnoreCase(getServiceStatus()) || "Na servisu".equalsIgnoreCase(getServiceStatus()); }

    public String getDisplayName() { return ((make == null ? "" : make) + " " + (model == null ? "" : model)).trim(); }
    public int getKilometersSinceService() { return Math.max(0, mileage - lastServiceMileage); }
    public int getServiceIntervalKm() { return "VELIKI".equalsIgnoreCase(getLastServiceType()) ? 30000 : 10000; }
    public boolean isServiceDue() { return getKilometersSinceService() >= getServiceIntervalKm(); }
    public long getRegistrationDaysLeft() { return registrationExpiry == null ? Long.MAX_VALUE : java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), registrationExpiry); }
    public long getTechnicalInspectionDaysLeft() { return technicalInspectionExpiry == null ? Long.MAX_VALUE : java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), technicalInspectionExpiry); }
    @Override public String toString() { return getDisplayName() + " — " + plate; }
}
