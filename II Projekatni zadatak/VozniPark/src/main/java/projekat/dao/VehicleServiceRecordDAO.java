package projekat.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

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
}