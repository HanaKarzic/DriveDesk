package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.model.Instructor;
import ba.unze.drivedesk.drivedesk.model.Vehicle;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Integration tests: require the migrated local development/test database.
 * Only create and remove uniquely identified test fixtures. Never reseed the database. */
class VehicleDAOTest {
    private final VehicleDAO dao = new MySQLVehicleDAO();

    @Test
    void shouldPerformVehicleCrudAndMaintenance() {
        int id = 0;
        try {
            Vehicle fixture = fixture();
            id = dao.insert(fixture);
            assertTrue(id > 0);
            Vehicle loaded = dao.findById(id).orElseThrow();
            assertEquals(fixture.getPlate(), loaded.getPlate());
            assertEquals(12000, loaded.getMileage());
            assertNull(loaded.getInstructorId());
            assertNull(loaded.getTechnicalInspectionExpiry());

            loaded.setModel("Edited");
            loaded.setServiceStatus("NA_SERVISU");
            assertTrue(dao.update(loaded));
            Vehicle updated = dao.findById(id).orElseThrow();
            assertEquals("Edited", updated.getModel());
            assertTrue(updated.isInService());

            assertTrue(dao.updateMileage(id, 13000));
            assertFalse(dao.updateMileage(id, 12500), "Kilometraža ne smije opadati.");
            assertEquals(13000, dao.findById(id).orElseThrow().getMileage());

            assertTrue(dao.markService(id, "VELIKI"));
            Vehicle serviced = dao.findById(id).orElseThrow();
            assertEquals(13000, serviced.getLastServiceMileage());
            assertEquals("VELIKI", serviced.getLastServiceType());
            assertNotNull(serviced.getLastServiceDate());
            assertFalse(serviced.isServiceDue());

            LocalDate expiry = LocalDate.now().plusYears(1);
            assertTrue(dao.renewRegistration(id, expiry));
            assertEquals(expiry, dao.findById(id).orElseThrow().getRegistrationExpiry());
            assertNull(dao.findById(id).orElseThrow().getTechnicalInspectionExpiry());
            assertTrue(dao.delete(id));
            assertTrue(dao.findById(id).isEmpty());
            id = 0;
        } finally {
            if (id > 0) dao.delete(id);
        }
    }

    @Test
    void shouldFindOnlyVehiclesAssignedToSelectedInstructor() {
        var instructor = new MySQLInstructorDAO().findAll().stream()
                .filter(Instructor::isActive).findFirst();
        assumeTrue(instructor.isPresent(), "Potreban je postojeći aktivni instruktor u testnoj bazi.");
        int instructorId = instructor.orElseThrow().getInstructorId();
        int assignedId = 0;
        int unassignedId = 0;
        try {
            Vehicle assigned = fixture();
            assigned.setInstructorId(instructorId);
            assignedId = dao.insert(assigned);
            unassignedId = dao.insert(fixture());

            final int expectedId = assignedId;
            final int unwantedId = unassignedId;
            var vehicles = dao.findByInstructorId(instructorId);
            assertTrue(vehicles.stream().anyMatch(v -> v.getVehicleId() == expectedId));
            assertFalse(vehicles.stream().anyMatch(v -> v.getVehicleId() == unwantedId));
            assertTrue(vehicles.stream().allMatch(v -> Integer.valueOf(instructorId).equals(v.getInstructorId())));
        } finally {
            try {
                if (assignedId > 0) dao.delete(assignedId);
            } finally {
                if (unassignedId > 0) dao.delete(unassignedId);
            }
        }
    }

    private Vehicle fixture() {
        Vehicle vehicle = new Vehicle();
        vehicle.setMake("DriveDesk test");
        vehicle.setModel("Vehicle");
        vehicle.setPlate("TEST-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        vehicle.setYear(2022);
        vehicle.setCategory("B");
        vehicle.setMileage(12000);
        vehicle.setLastServiceMileage(11000);
        vehicle.setServiceStatus("AKTIVNO");
        return vehicle;
    }
}
