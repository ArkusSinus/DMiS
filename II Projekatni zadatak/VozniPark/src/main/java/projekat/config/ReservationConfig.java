package projekat.config;

import projekat.model.enums.LockingMode;

public final class ReservationConfig {

    public static final LockingMode LOCKING_MODE = LockingMode.valueOf(
            System.getProperty("reservation.locking", "PESSIMISTIC")
    );

    private ReservationConfig() {
    }
}