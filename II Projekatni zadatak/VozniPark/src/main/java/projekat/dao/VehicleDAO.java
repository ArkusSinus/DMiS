package projekat.dao;

import projekat.model.Vehicle;
import projekat.model.enums.VehicleCategory;
import projekat.model.enums.VehicleStatus;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class VehicleDAO {

    public List<Vehicle> findAll(Connection connection, VehicleStatus status, VehicleCategory category, int page, int size) throws SQLException {

        StringBuilder sql = new StringBuilder(
                "SELECT * FROM vehicles WHERE 1 = 1"
        );

        List<Object> parameters = new ArrayList<>();

        if (status != null) {
            sql.append(" AND status = ?");
            parameters.add(status.name());
        }

        if (category != null) {
            sql.append(" AND category = ?");
            parameters.add(category.name());
        }

        sql.append(" ORDER BY id LIMIT ? OFFSET ?");

        parameters.add(size);
        parameters.add((long) page * size);

        List<Vehicle> vehicles = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {

            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    vehicles.add(mapVehicle(resultSet));
                }
            }
        }

        return vehicles;
    }

    public Optional<Vehicle> findById(Connection connection, Long id) throws SQLException {

        String sql = "SELECT * FROM vehicles WHERE id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(mapVehicle(resultSet));
                }
            }
        }

        return Optional.empty();
    }

    public Vehicle save(Connection connection, Vehicle vehicle) throws SQLException {

        String sql = """
                INSERT INTO vehicles
                (registration_number, brand, model, category,
                 status, kilometers, last_service_km)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, vehicle.getRegistrationNumber());
            statement.setString(2, vehicle.getBrand());
            statement.setString(3, vehicle.getModel());
            statement.setString(4, vehicle.getCategory().name());
            statement.setString(5, vehicle.getStatus().name());
            statement.setInt(6, vehicle.getKilometers());
            statement.setInt(7, vehicle.getLastServiceKm());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {

                if (keys.next()) {
                    vehicle.setId(keys.getLong(1));
                    vehicle.setVersion(0L);
                } else {
                    throw new SQLException("ID vozila nije generisan.");
                }
            }
        }

        return vehicle;
    }

    public boolean update(Connection connection, Vehicle vehicle) throws SQLException {

        String sql = """
                UPDATE vehicles
                SET registration_number = ?,
                    brand = ?,
                    model = ?,
                    category = ?,
                    status = ?,
                    kilometers = ?,
                    last_service_km = ?,
                    version = version + 1
                WHERE id = ? AND version = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, vehicle.getRegistrationNumber());
            statement.setString(2, vehicle.getBrand());
            statement.setString(3, vehicle.getModel());
            statement.setString(4, vehicle.getCategory().name());
            statement.setString(5, vehicle.getStatus().name());
            statement.setInt(6, vehicle.getKilometers());
            statement.setInt(7, vehicle.getLastServiceKm());
            statement.setLong(8, vehicle.getId());
            statement.setLong(9, vehicle.getVersion());

            int affectedRows = statement.executeUpdate();

            if (affectedRows > 0) {
                vehicle.setVersion(vehicle.getVersion() + 1);
                return true;
            }

            return false;
        }
    }

    public boolean delete(Connection connection, Long id) throws SQLException {

        String sql = "DELETE FROM vehicles WHERE id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            return statement.executeUpdate() > 0;
        }
    }

    public int count(Connection connection) throws SQLException {

        String sql = "SELECT COUNT(*) FROM vehicles";

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            resultSet.next();

            return resultSet.getInt(1);
        }
    }

    public boolean existsByRegistrationNumber(Connection connection, String registrationNumber) throws SQLException {

        String sql = """
                SELECT 1 FROM vehicles
                WHERE registration_number = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, registrationNumber);

            try (ResultSet resultSet = statement.executeQuery()) {

                return resultSet.next();
            }
        }
    }

    public void lockFleet(Connection connection) throws SQLException {

        String sql = """
                SELECT id FROM fleet_guard
                WHERE id = 1 FOR UPDATE
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (!resultSet.next()) {
                throw new SQLException("Fleet guard nije pronadjen.");
            }
        }
    }

    private Vehicle mapVehicle(ResultSet resultSet) throws SQLException {

        Vehicle vehicle = new Vehicle();

        vehicle.setId(resultSet.getLong("id"));
        vehicle.setRegistrationNumber(resultSet.getString("registration_number"));
        vehicle.setBrand(resultSet.getString("brand"));
        vehicle.setModel(resultSet.getString("model"));

        vehicle.setCategory(
                VehicleCategory.valueOf(resultSet.getString("category"))
        );

        vehicle.setStatus(
                VehicleStatus.valueOf(resultSet.getString("status"))
        );

        vehicle.setKilometers(resultSet.getInt("kilometers"));
        vehicle.setLastServiceKm(resultSet.getInt("last_service_km"));
        vehicle.setVersion(resultSet.getLong("version"));

        return vehicle;
    }

    public void lockVehicle(Connection connection, Long id) throws SQLException {

        String sql = "SELECT id FROM vehicles WHERE id = ? FOR UPDATE";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
            }
        }
    }

    public boolean hasActiveReservations(Connection connection, Long vehicleId) throws SQLException {

        String sql = """
            SELECT 1 FROM reservations
            WHERE vehicle_id = ? AND status = 'ACTIVE'
            LIMIT 1
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, vehicleId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public boolean existsByRegistrationNumberExcludingId(Connection connection, String registrationNumber, Long id) throws SQLException {

        String sql = """
            SELECT 1 FROM vehicles
            WHERE registration_number = ? AND id <> ?
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, registrationNumber);
            statement.setLong(2, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public boolean incrementVersion(Connection connection, Long id, long version) throws SQLException {

        String sql = """
            UPDATE vehicles
            SET version = version + 1
            WHERE id = ? AND version = ?
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);
            statement.setLong(2, version);

            return statement.executeUpdate() == 1;
        }
    }
}