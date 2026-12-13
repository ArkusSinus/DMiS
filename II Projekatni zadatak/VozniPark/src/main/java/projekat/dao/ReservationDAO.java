package projekat.dao;

import projekat.model.Reservation;
import projekat.model.enums.ReservationStatus;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ReservationDAO {

    public List<Reservation> findAll(Connection connection, Long userId, Long vehicleId, ReservationStatus status, int page, int size) throws SQLException {

        StringBuilder sql = new StringBuilder(
                "SELECT * FROM reservations WHERE 1 = 1"
        );

        List<Object> parameters = new ArrayList<>();

        if (userId != null) {
            sql.append(" AND user_id = ?");
            parameters.add(userId);
        }

        if (vehicleId != null) {
            sql.append(" AND vehicle_id = ?");
            parameters.add(vehicleId);
        }

        if (status != null) {
            sql.append(" AND status = ?");
            parameters.add(status.name());
        }

        sql.append(" ORDER BY id LIMIT ? OFFSET ?");

        parameters.add(size);
        parameters.add((long) page * size);

        List<Reservation> reservations = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {

            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    reservations.add(mapReservation(resultSet));
                }
            }
        }

        return reservations;
    }

    public Optional<Reservation> findById(Connection connection, Long id) throws SQLException {

        String sql = "SELECT * FROM reservations WHERE id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(mapReservation(resultSet));
                }
            }
        }

        return Optional.empty();
    }

    public Reservation save(Connection connection, Reservation reservation) throws SQLException {

        String sql = """
                INSERT INTO reservations
                (user_id, vehicle_id, start_date, end_date, status)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setLong(1, reservation.getUserId());
            statement.setLong(2, reservation.getVehicleId());
            statement.setObject(3, reservation.getStartDate());
            statement.setObject(4, reservation.getEndDate());
            statement.setString(5, reservation.getStatus().name());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {

                if (keys.next()) {
                    reservation.setId(keys.getLong(1));
                } else {
                    throw new SQLException("ID rezervacije nije generisan.");
                }
            }
        }

        return reservation;
    }

    public boolean hasOverlappingReservation(Connection connection, Long vehicleId, LocalDate startDate, LocalDate endDate) throws SQLException {

        String sql = """
                SELECT 1 FROM reservations
                WHERE vehicle_id = ?
                  AND status = 'ACTIVE'
                  AND start_date < ?
                  AND end_date > ?
                LIMIT 1
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, vehicleId);
            statement.setObject(2, endDate);
            statement.setObject(3, startDate);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public int countActiveByUser(Connection connection, Long userId) throws SQLException {

        String sql = """
                SELECT COUNT(*) FROM reservations
                WHERE user_id = ?
                  AND status = 'ACTIVE'
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {

                resultSet.next();

                return resultSet.getInt(1);
            }
        }
    }

    private Reservation mapReservation(ResultSet resultSet) throws SQLException {

        Reservation reservation = new Reservation();

        reservation.setId(resultSet.getLong("id"));
        reservation.setUserId(resultSet.getLong("user_id"));
        reservation.setVehicleId(resultSet.getLong("vehicle_id"));

        reservation.setStartDate(
                resultSet.getObject("start_date", LocalDate.class)
        );

        reservation.setEndDate(
                resultSet.getObject("end_date", LocalDate.class)
        );

        reservation.setStatus(
                ReservationStatus.valueOf(resultSet.getString("status"))
        );

        reservation.setReturnedKm(
                resultSet.getObject("returned_km", Integer.class)
        );

        return reservation;
    }


    public Optional<Reservation> findByIdForUpdate(Connection connection, Long id) throws SQLException {

        String sql = "SELECT * FROM reservations WHERE id = ? FOR UPDATE";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(mapReservation(resultSet));
                }
            }
        }

        return Optional.empty();
    }

    public boolean update(Connection connection, Reservation reservation) throws SQLException {

        String sql = """
            UPDATE reservations
            SET status = ?, returned_km = ?
            WHERE id = ?
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, reservation.getStatus().name());
            statement.setObject(2, reservation.getReturnedKm());
            statement.setLong(3, reservation.getId());

            return statement.executeUpdate() > 0;
        }
    }
}