package projekat.voznipark2.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import projekat.voznipark2.model.enums.LockingMode;

@Component
public class ReservationConfig {

    private final LockingMode lockingMode;

    public ReservationConfig(
            @Value("${reservation.locking}") LockingMode lockingMode
    ) {
        this.lockingMode = lockingMode;
    }

    public LockingMode getLockingMode() {
        return lockingMode;
    }
}