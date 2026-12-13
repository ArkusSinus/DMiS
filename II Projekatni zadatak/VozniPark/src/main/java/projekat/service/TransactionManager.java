package projekat.service;

import projekat.config.DatabaseConnection;
import projekat.exception.ConflictException;

import java.sql.Connection;
import java.sql.SQLException;

public final class TransactionManager {

    private TransactionManager() {
    }

    public static <T> T execute(TransactionOperation<T> operation) {

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setTransactionIsolation(
                    Connection.TRANSACTION_READ_COMMITTED
            );

            connection.setAutoCommit(false);

            try {

                T result = operation.execute(connection);

                connection.commit();

                return result;

            } catch (SQLException | RuntimeException e) {

                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    e.addSuppressed(rollbackException);
                }

                throw e;
            }

        } catch (SQLException e) {

            if (e.getErrorCode() == 1062) {
                throw new ConflictException("Podatak sa istom jedinstvenom vrednoscu vec postoji.");
            }

            if (e.getErrorCode() == 1451 || e.getErrorCode() == 1452) {
                throw new ConflictException("Konflikt sa povezanim podacima.");
            }

            if (e.getErrorCode() == 1213 || e.getErrorCode() == 1205) {
                throw new ConflictException("Konflikt prilikom izvrsavanja transakcije.");
            }

            throw new RuntimeException("Greska prilikom rada sa bazom.", e);
        }
    }

    @FunctionalInterface
    public interface TransactionOperation<T> {

        T execute(Connection connection) throws SQLException;
    }
}