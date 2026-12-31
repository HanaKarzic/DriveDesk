package ba.unze.drivedesk.drivedesk.dao;

import ba.unze.drivedesk.drivedesk.database.DatabaseConnection;
import ba.unze.drivedesk.drivedesk.model.Vehicle;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MySQLVehicleDAO implements VehicleDAO {
    private static final String SELECT = "SELECT v.*, CONCAT(i.first_name, ' ', i.last_name) instructor_name FROM vehicles v LEFT JOIN instructors i ON i.instructor_id=v.instructor_id";
    @Override public List<Vehicle> findAll() { return query(SELECT + " ORDER BY v.vehicle_id", null); }
    @Override public List<Vehicle> findByInstructorId(int instructorId) { return query(SELECT + " WHERE v.instructor_id=? ORDER BY v.vehicle_id", instructorId); }
    @Override public Optional<Vehicle> findById(int vehicleId) { return query(SELECT + " WHERE v.vehicle_id=?", vehicleId).stream().findFirst(); }

    private List<Vehicle> query(String sql, Integer id) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                if (id != null) statement.setInt(1, id);
                try (ResultSet rs = statement.executeQuery()) {
                    List<Vehicle> result = new ArrayList<>();
                    while (rs.next()) {
                        Vehicle vehicle = new Vehicle();
                        vehicle.setVehicleId(rs.getInt("vehicle_id"));
                        vehicle.setMake(rs.getString("make"));
                        vehicle.setModel(rs.getString("model"));
                        vehicle.setPlate(rs.getString("plate"));
                        vehicle.setYear(rs.getInt("model_year"));
                        vehicle.setCategory(rs.getString("category"));
                        vehicle.setFuelTransmission(rs.getString("fuel_transmission"));
                        int instructorId = rs.getInt("instructor_id");
                        vehicle.setInstructorId(rs.wasNull() ? null : instructorId);
                        vehicle.setInstructorName(rs.getString("instructor_name"));
                        vehicle.setMileage(rs.getInt("mileage"));
                        vehicle.setLastServiceMileage(rs.getInt("last_service_mileage"));
                        Date serviceDate = rs.getDate("last_service_date");
                        vehicle.setLastServiceDate(serviceDate == null ? null : serviceDate.toLocalDate());
                        vehicle.setLastServiceType(rs.getString("last_service_type"));
                        Date regDate = rs.getDate("registration_expiry");
                        vehicle.setRegistrationExpiry(regDate == null ? null : regDate.toLocalDate());
                        Date techDate = rs.getDate("technical_inspection_expiry");
                        vehicle.setTechnicalInspectionExpiry(techDate == null ? null : techDate.toLocalDate());
                        vehicle.setServiceStatus(rs.getString("service_status"));
                        result.add(vehicle);
                    }
                    return result;
                }
            }
        } catch (SQLException ex) { throw new DAOException("Greška pri čitanju voznog parka.", ex); }
    }

    @Override public int insert(Vehicle v) {
        String sql = "INSERT INTO vehicles(make,model,plate,model_year,category,fuel_transmission,instructor_id,mileage,last_service_mileage,last_service_date,last_service_type,registration_expiry,technical_inspection_expiry,service_status) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = DatabaseConnection.getConnection()) {
            try (PreparedStatement s = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                bind(s, v);
                s.executeUpdate();
                try (ResultSet keys = s.getGeneratedKeys()) { if (keys.next()) return keys.getInt(1); }
                throw new DAOException("Vozilo nije dodano.");
            }
        } catch (SQLException ex) { throw new DAOException("Greška pri dodavanju vozila.", ex); }
    }
    @Override public boolean update(Vehicle v) {
        String sql = "UPDATE vehicles SET make=?,model=?,plate=?,model_year=?,category=?,fuel_transmission=?,instructor_id=?,mileage=?,last_service_mileage=?,last_service_date=?,last_service_type=?,registration_expiry=?,technical_inspection_expiry=?,service_status=? WHERE vehicle_id=?";
        try (Connection c = DatabaseConnection.getConnection()) {
            try (PreparedStatement s = c.prepareStatement(sql)) { bind(s, v); s.setInt(15, v.getVehicleId()); return s.executeUpdate() > 0; }
        } catch (SQLException ex) { throw new DAOException("Greška pri izmjeni vozila.", ex); }
    }
    private void bind(PreparedStatement s, Vehicle v) throws SQLException {
        s.setString(1, v.getMake());
        s.setString(2, v.getModel());
        s.setString(3, v.getPlate());
        s.setInt(4, v.getYear());
        s.setString(5, v.getCategory());
        s.setString(6, v.getFuelTransmission());
        if (v.getInstructorId() == null) s.setNull(7, Types.INTEGER); else s.setInt(7, v.getInstructorId());
        s.setInt(8, v.getMileage());
        s.setInt(9, v.getLastServiceMileage());
        if (v.getLastServiceDate() == null) s.setNull(10, Types.DATE); else s.setDate(10, Date.valueOf(v.getLastServiceDate()));
        s.setString(11, v.getLastServiceType());
        if (v.getRegistrationExpiry() == null) s.setNull(12, Types.DATE); else s.setDate(12, Date.valueOf(v.getRegistrationExpiry()));
        LocalDate tech = v.getTechnicalInspectionExpiry();
        if (tech == null) s.setNull(13, Types.DATE); else s.setDate(13, Date.valueOf(tech));
        s.setString(14, v.isInService() ? "NA_SERVISU" : "AKTIVNO");
    }
    @Override public boolean delete(int id) { return execute("DELETE FROM vehicles WHERE vehicle_id=?", s -> s.setInt(1,id)); }
    @Override public boolean updateMileage(int id,int mileage) { return execute("UPDATE vehicles SET mileage=? WHERE vehicle_id=? AND mileage<=?", s -> {s.setInt(1,mileage);s.setInt(2,id);s.setInt(3,mileage);}); }
    @Override public boolean updateMileageForInstructor(int id, int instructorId, int mileage) {
        return execute("UPDATE vehicles SET mileage=? WHERE vehicle_id=? AND instructor_id=? AND mileage<=?",
                s -> { s.setInt(1, mileage); s.setInt(2, id); s.setInt(3, instructorId); s.setInt(4, mileage); });
    }
    @Override public boolean markService(int id, String serviceType) { return execute("UPDATE vehicles SET last_service_mileage=mileage,last_service_date=CURRENT_DATE,last_service_type=? WHERE vehicle_id=?", s -> {s.setString(1, "VELIKI".equalsIgnoreCase(serviceType) ? "VELIKI" : "MALI");s.setInt(2,id);}); }
    @Override public boolean renewRegistration(int id, LocalDate expiry) { return execute("UPDATE vehicles SET registration_expiry=? WHERE vehicle_id=?", s -> {s.setDate(1,Date.valueOf(expiry));s.setInt(2,id);}); }
    private boolean execute(String sql, Binder binder) { try(Connection c=DatabaseConnection.getConnection();PreparedStatement s=c.prepareStatement(sql)){binder.bind(s);return s.executeUpdate()>0;}catch(SQLException ex){throw new DAOException("Greška pri ažuriranju vozila.",ex);} }
    @FunctionalInterface private interface Binder { void bind(PreparedStatement statement) throws SQLException; }
}
