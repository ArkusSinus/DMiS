package projekat.dao;

import projekat.model.VehicleServiceRecord;
import projekat.model.enums.ServiceStatus;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class VehicleServiceRecordDAO {

    public void createPendingService(Connection connection, Long vehicleId, int kilometers) throws SQLException {

        String sql = """
                INSERT INTO services
                (vehicle_id, service_date, kilometers, status)
                VALUES (?, CURRENT_DATE, ?, 'PENDING')
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, vehicleId);
            statement.setInt(2, kilometers);

            statement.executeUpdate();
        }
    }

    public Optional<VehicleServiceRecord> findById(Connection connection, Long id) throws SQLException {

        String sql = "SELECT * FROM services WHERE id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(mapService(resultSet));
                }
            }
        }

        return Optional.empty();
    }

    public List<VehicleServiceRecord> findAll(Connection connection, ServiceStatus status, int page, int size) throws SQLException {

        String sql = "SELECT * FROM services WHERE 1 = 1";

        if (status != null) {
            sql += " AND status = ?";
        }

        sql += " ORDER BY id LIMIT ? OFFSET ?";

        List<VehicleServiceRecord> services = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            int index = 1;

            if (status != null) {
                statement.setString(index++, status.name());
            }

            statement.setInt(index++, size);
            statement.setLong(index, (long) page * size);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    services.add(mapService(resultSet));
                }
            }
        }

        return services;
    }

    public boolean complete(Connection connection, Long id) throws SQLException {

        String sql = """
                UPDATE services
                SET status = 'COMPLETED',
                    completed_date = CURRENT_DATE
                WHERE id = ? AND status = 'PENDING'
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            return statement.executeUpdate() > 0;
        }
    }

    private VehicleServiceRecord mapService(ResultSet resultSet) throws SQLException {

        return new VehicleServiceRecord(
                resultSet.getLong("id"),
                resultSet.getLong("vehicle_id"),
                resultSet.getObject("service_date", LocalDate.class),
                resultSet.getInt("kilometers"),
                ServiceStatus.valueOf(resultSet.getString("status")),
                resultSet.getObject("completed_date", LocalDate.class)
        );
    }
}