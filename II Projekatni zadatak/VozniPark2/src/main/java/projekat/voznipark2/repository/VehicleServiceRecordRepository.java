package projekat.voznipark2.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import projekat.voznipark2.model.VehicleServiceRecord;

import java.util.Optional;

public interface VehicleServiceRecordRepository
        extends JpaRepository<VehicleServiceRecord, Long>,
        JpaSpecificationExecutor<VehicleServiceRecord> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<VehicleServiceRecord> findLockedById(Long id);

    @Override
    @EntityGraph(attributePaths = {"vehicle"})
    Page<VehicleServiceRecord> findAll(
            Specification<VehicleServiceRecord> specification,
            Pageable pageable
    );
}