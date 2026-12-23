package projekat.voznipark2.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import projekat.voznipark2.model.FleetGuard;

import java.util.Optional;

public interface FleetGuardRepository
        extends JpaRepository<FleetGuard, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<FleetGuard> findLockedById(Integer id);
}
