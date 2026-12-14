package projekat.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserDAO {

    public boolean existsById(Connection connection, Long id) throws SQLException {

        String sql = "SELECT id FROM users WHERE id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public boolean lockUser(Connection connection, Long id) throws SQLException {

        String sql = "SELECT id FROM users WHERE id = ? FOR UPDATE";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public long findVersion(Connection connection, Long id) throws SQLException {

        String sql = "SELECT version FROM users WHERE id = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getLong("version");
                }

                return -1L;
            }
        }
    }

    public boolean incrementVersion(Connection connection, Long id, long version) throws SQLException {

        String sql = """
            UPDATE users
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