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
    private static volatile boolean schemaInitialized = false;

    private record SeedSpec(String make, String model, int year, String category, String fuel,
                            int mileage, int lastServiceMileage, String serviceType,
                            int regDaysOffset, int techDaysOffset, String status) {}

    private static final List<SeedSpec> DEFAULT_FLEET = List.of(
            new SeedSpec("VW", "Golf VII", 2019, "B", "Dizel · Manuelni", 148200, 139000, "MALI", 12, 12, "AKTIVNO"),
            new SeedSpec("VW", "Golf VIII", 2022, "B", "Dizel · Automatik", 64500, 58200, "MALI", 167, 167, "AKTIVNO"),
            new SeedSpec("Audi", "A3", 2021, "B", "Dizel · Manuelni", 92400, 80500, "MALI", 245, 15, "NA_SERVISU"),
            new SeedSpec("Škoda", "Octavia", 2022, "B", "Benzin · Manuelni", 81300, 76000, "MALI", 24, 24, "AKTIVNO"),
            new SeedSpec("MAN", "TGL 12.220", 2020, "C", "Dizel · Manuelni", 215000, 199500, "VELIKI", 198, 198, "AKTIVNO"),
            new SeedSpec("Renault", "Clio V", 2023, "B", "Benzin · Manuelni", 42700, 36500, "MALI", 310, 310, "AKTIVNO")
    );

    public static synchronized void ensureSchemaAndSeed(Connection connection) {
        if (schemaInitialized) return;
        try (Statement st = connection.createStatement()) {
            st.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS vehicles (
                        vehicle_id INT AUTO_INCREMENT PRIMARY KEY,
                        make VARCHAR(80) NOT NULL,
                        model VARCHAR(80) NOT NULL,
                        plate VARCHAR(20) NOT NULL UNIQUE,
                        model_year SMALLINT NOT NULL,
                        category VARCHAR(16) NOT NULL DEFAULT 'B',
                        fuel_transmission VARCHAR(60) NOT NULL DEFAULT 'Dizel · Manuelni',
                        instructor_id INT NULL,
                        mileage INT NOT NULL DEFAULT 0,
                        last_service_mileage INT NOT NULL DEFAULT 0,
                        last_service_date DATE NULL,
                        last_service_type ENUM('MALI', 'VELIKI') NOT NULL DEFAULT 'MALI',
                        registration_expiry DATE NULL,
                        technical_inspection_expiry DATE NULL,
                        service_status ENUM('AKTIVNO', 'NA_SERVISU') NOT NULL DEFAULT 'AKTIVNO',
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        CONSTRAINT fk_vehicles_instructor FOREIGN KEY (instructor_id)
                            REFERENCES instructors(instructor_id) ON UPDATE CASCADE ON DELETE SET NULL
                    ) ENGINE=InnoDB
                    """);
            addColumnIfMissing(connection, "last_service_type",
                    "ALTER TABLE vehicles ADD COLUMN last_service_type ENUM('MALI', 'VELIKI') NOT NULL DEFAULT 'MALI' AFTER last_service_date");
            addColumnIfMissing(connection, "category",
                    "ALTER TABLE vehicles ADD COLUMN category VARCHAR(16) NOT NULL DEFAULT 'B' AFTER model_year");
            addColumnIfMissing(connection, "fuel_transmission",
                    "ALTER TABLE vehicles ADD COLUMN fuel_transmission VARCHAR(60) NOT NULL DEFAULT 'Dizel · Manuelni' AFTER category");
            addColumnIfMissing(connection, "technical_inspection_expiry",
                    "ALTER TABLE vehicles ADD COLUMN technical_inspection_expiry DATE NULL AFTER registration_expiry");
            addColumnIfMissing(connection, "service_status",
                    "ALTER TABLE vehicles ADD COLUMN service_status ENUM('AKTIVNO', 'NA_SERVISU') NOT NULL DEFAULT 'AKTIVNO' AFTER technical_inspection_expiry");

            seedMissingInstructorVehicles(connection);
            schemaInitialized = true;
        } catch (SQLException ignored) {
            // Leave schemaInitialized false so a future call can retry after DB fixes.
        }
    }

    private static void addColumnIfMissing(Connection connection, String columnName, String alterSql) throws SQLException {
        String check = "SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'vehicles' AND COLUMN_NAME = ?";
        try (PreparedStatement ps = connection.prepareStatement(check)) {
            ps.setString(1, columnName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && rs.getInt(1) == 0) {
                    try (Statement st = connection.createStatement()) {
                        st.executeUpdate(alterSql);
                    }
                }
            }
        }
    }

    private static void seedMissingInstructorVehicles(Connection connection) throws SQLException {
        List<Integer> instructorIds = new ArrayList<>();
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery("SELECT instructor_id FROM instructors ORDER BY instructor_id")) {
            while (rs.next()) instructorIds.add(rs.getInt(1));
        }

        int vehicleCount = 0;
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM vehicles")) {
            if (rs.next()) vehicleCount = rs.getInt(1);
        }

        String insertSql = """
                INSERT IGNORE INTO vehicles(
                    make, model, plate, model_year, category, fuel_transmission,
                    instructor_id, mileage, last_service_mileage, last_service_date,
                    last_service_type, registration_expiry, technical_inspection_expiry, service_status
                ) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """;

        if (!instructorIds.isEmpty()) {
            try (PreparedStatement checkPs = connection.prepareStatement("SELECT COUNT(*) FROM vehicles WHERE instructor_id=?");
                 PreparedStatement insPs = connection.prepareStatement(insertSql)) {
                int idx = 0;
                for (Integer instId : instructorIds) {
                    checkPs.setInt(1, instId);
                    boolean exists;
                    try (ResultSet rs = checkPs.executeQuery()) {
                        exists = rs.next() && rs.getInt(1) > 0;
                    }
                    if (!exists) {
                        SeedSpec spec = DEFAULT_FLEET.get(idx % DEFAULT_FLEET.size());
                        String plate = String.format("A%02d-K-%03d", (instId * 17) % 90 + 10, (instId * 111) % 900 + 100);
                        bindSeed(insPs, spec, plate, instId, idx);
                        insPs.executeUpdate();
                    }
                    idx++;
                }
            }
        } else if (vehicleCount == 0) {
            try (PreparedStatement insPs = connection.prepareStatement(insertSql)) {
                for (int i = 0; i < DEFAULT_FLEET.size(); i++) {
                    SeedSpec spec = DEFAULT_FLEET.get(i);
                    String plate = String.format("A%02d-K-%03d", 20 + i * 7, 110 + i * 123);
                    bindSeed(insPs, spec, plate, null, i);
                    insPs.executeUpdate();
                }
            }
        }
    }

    private static void bindSeed(PreparedStatement ps, SeedSpec spec, String plate, Integer instructorId, int idx) throws SQLException {
        ps.setString(1, spec.make());
        ps.setString(2, spec.model());
        ps.setString(3, plate);
        ps.setInt(4, spec.year());
        ps.setString(5, spec.category());
        ps.setString(6, spec.fuel());
        if (instructorId == null) ps.setNull(7, Types.INTEGER); else ps.setInt(7, instructorId);
        ps.setInt(8, spec.mileage());
        ps.setInt(9, spec.lastServiceMileage());
        ps.setDate(10, Date.valueOf(LocalDate.now().minusDays(45L + (idx % 6) * 20L)));
        ps.setString(11, spec.serviceType());
        ps.setDate(12, Date.valueOf(LocalDate.now().plusDays(spec.regDaysOffset())));
        ps.setDate(13, Date.valueOf(LocalDate.now().plusDays(spec.techDaysOffset())));
        ps.setString(14, spec.status());
    }

    public static List<Vehicle> buildDemoFleetFallback() {
        String[] instructors = {"Amila Čehajić", "Adnan Mešić", "Emir Spahić", "Selma Kovačević", "Haris Delić", "Lejla Babić"};
        String[] plates = {"A27-K-211", "A44-K-322", "A61-K-433", "A78-K-544", "A95-K-655", "A12-K-766"};
        List<Vehicle> list = new ArrayList<>();
        for (int i = 0; i < DEFAULT_FLEET.size(); i++) {
            SeedSpec s = DEFAULT_FLEET.get(i);
            Vehicle v = new Vehicle();
            v.setVehicleId(-(i + 1));
            v.setMake(s.make());
            v.setModel(s.model());
            v.setPlate(plates[i]);
            v.setYear(s.year());
            v.setCategory(s.category());
            v.setFuelTransmission(s.fuel());
            v.setInstructorId(i + 1);
            v.setInstructorName(instructors[i]);
            v.setMileage(s.mileage());
            v.setLastServiceMileage(s.lastServiceMileage());
            v.setLastServiceDate(LocalDate.now().minusDays(45L + i * 20L));
            v.setLastServiceType(s.serviceType());
            v.setRegistrationExpiry(LocalDate.now().plusDays(s.regDaysOffset()));
            v.setTechnicalInspectionExpiry(LocalDate.now().plusDays(s.techDaysOffset()));
            v.setServiceStatus(s.status());
            list.add(v);
        }
        return list;
    }

    @Override public List<Vehicle> findAll() { return query(SELECT + " ORDER BY v.vehicle_id", null); }
    @Override public List<Vehicle> findByInstructorId(int instructorId) { return query(SELECT + " WHERE v.instructor_id=? ORDER BY v.vehicle_id", instructorId); }
    @Override public Optional<Vehicle> findById(int vehicleId) { return query(SELECT + " WHERE v.vehicle_id=?", vehicleId).stream().findFirst(); }

    private List<Vehicle> query(String sql, Integer id) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            ensureSchemaAndSeed(connection);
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
                        vehicle.setCategory(readOptionalString(rs, "category", "B"));
                        vehicle.setFuelTransmission(readOptionalString(rs, "fuel_transmission", "Dizel · Manuelni"));
                        int instructorId = rs.getInt("instructor_id");
                        vehicle.setInstructorId(rs.wasNull() ? null : instructorId);
                        vehicle.setInstructorName(rs.getString("instructor_name"));
                        vehicle.setMileage(rs.getInt("mileage"));
                        vehicle.setLastServiceMileage(rs.getInt("last_service_mileage"));
                        Date serviceDate = rs.getDate("last_service_date");
                        vehicle.setLastServiceDate(serviceDate == null ? null : serviceDate.toLocalDate());
                        vehicle.setLastServiceType(readOptionalString(rs, "last_service_type", "MALI"));
                        Date regDate = rs.getDate("registration_expiry");
                        vehicle.setRegistrationExpiry(regDate == null ? null : regDate.toLocalDate());
                        Date techDate = readOptionalDate(rs, "technical_inspection_expiry");
                        vehicle.setTechnicalInspectionExpiry(techDate == null ? vehicle.getRegistrationExpiry() : techDate.toLocalDate());
                        vehicle.setServiceStatus(readOptionalString(rs, "service_status", "AKTIVNO"));
                        result.add(vehicle);
                    }
                    return result;
                }
            }
        } catch (SQLException ex) { throw new DAOException("Greška pri čitanju voznog parka.", ex); }
    }

    private String readOptionalString(ResultSet rs, String col, String fallback) {
        try {
            String value = rs.getString(col);
            return value == null || value.isBlank() ? fallback : value;
        } catch (SQLException ignored) {
            return fallback;
        }
    }

    private Date readOptionalDate(ResultSet rs, String col) {
        try {
            return rs.getDate(col);
        } catch (SQLException ignored) {
            return null;
        }
    }

    @Override public int insert(Vehicle v) {
        String sql = "INSERT INTO vehicles(make,model,plate,model_year,category,fuel_transmission,instructor_id,mileage,last_service_mileage,last_service_date,last_service_type,registration_expiry,technical_inspection_expiry,service_status) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = DatabaseConnection.getConnection()) {
            ensureSchemaAndSeed(c);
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
            ensureSchemaAndSeed(c);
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
        LocalDate tech = v.getTechnicalInspectionExpiry() != null ? v.getTechnicalInspectionExpiry() : v.getRegistrationExpiry();
        if (tech == null) s.setNull(13, Types.DATE); else s.setDate(13, Date.valueOf(tech));
        s.setString(14, v.isInService() ? "NA_SERVISU" : "AKTIVNO");
    }
    @Override public boolean delete(int id) { return execute("DELETE FROM vehicles WHERE vehicle_id=?", s -> s.setInt(1,id)); }
    @Override public boolean updateMileage(int id,int mileage) { return execute("UPDATE vehicles SET mileage=? WHERE vehicle_id=? AND mileage<=?", s -> {s.setInt(1,mileage);s.setInt(2,id);s.setInt(3,mileage);}); }
    @Override public boolean markService(int id, String serviceType) { return execute("UPDATE vehicles SET last_service_mileage=mileage,last_service_date=CURRENT_DATE,last_service_type=? WHERE vehicle_id=?", s -> {s.setString(1, "VELIKI".equalsIgnoreCase(serviceType) ? "VELIKI" : "MALI");s.setInt(2,id);}); }
    @Override public boolean renewRegistration(int id, LocalDate expiry) { return execute("UPDATE vehicles SET registration_expiry=? WHERE vehicle_id=?", s -> {s.setDate(1,Date.valueOf(expiry));s.setInt(2,id);}); }
    private boolean execute(String sql, Binder binder) { try(Connection c=DatabaseConnection.getConnection();PreparedStatement s=c.prepareStatement(sql)){binder.bind(s);return s.executeUpdate()>0;}catch(SQLException ex){throw new DAOException("Greška pri ažuriranju vozila.",ex);} }
    @FunctionalInterface private interface Binder { void bind(PreparedStatement statement) throws SQLException; }
}
