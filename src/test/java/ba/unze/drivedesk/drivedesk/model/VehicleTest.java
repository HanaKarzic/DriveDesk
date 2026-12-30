package ba.unze.drivedesk.drivedesk.model;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class VehicleTest {
    @Test void serviceDueDependsOnRecordedServiceAndMileage() {
        Vehicle vehicle = new Vehicle();
        vehicle.setMileage(10000);
        vehicle.setLastServiceMileage(1);
        assertFalse(vehicle.isServiceDue());
        vehicle.setLastServiceMileage(0);
        assertTrue(vehicle.isServiceDue());
        vehicle.setLastServiceType("VELIKI");
        assertFalse(vehicle.isServiceDue());
    }

    @Test void missingExpiryIsNotReportedAsExpiredOrInvented() {
        Vehicle vehicle = new Vehicle();
        assertEquals(Long.MAX_VALUE, vehicle.getRegistrationDaysLeft());
        assertEquals(Long.MAX_VALUE, vehicle.getTechnicalInspectionDaysLeft());
        vehicle.setRegistrationExpiry(LocalDate.now().plusDays(10));
        vehicle.setTechnicalInspectionExpiry(LocalDate.now().minusDays(1));
        assertEquals(10, vehicle.getRegistrationDaysLeft());
        assertEquals(-1, vehicle.getTechnicalInspectionDaysLeft());
    }
}
