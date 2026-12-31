package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.model.Vehicle;
import java.util.List;
import java.util.Optional;

public interface VehicleDAO {
    List<Vehicle> findAll();
    List<Vehicle> findByInstructorId(int instructorId);
    Optional<Vehicle> findById(int vehicleId);
    int insert(Vehicle vehicle);
    boolean update(Vehicle vehicle);
    boolean delete(int vehicleId);
    boolean updateMileage(int vehicleId, int mileage);
    boolean updateMileageForInstructor(int vehicleId, int instructorId, int mileage);
    boolean markService(int vehicleId, String serviceType);
    boolean renewRegistration(int vehicleId, java.time.LocalDate expiry);
}
