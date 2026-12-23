package projekat.voznipark2.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import projekat.voznipark2.model.Reservation;
import projekat.voznipark2.model.enums.ReservationStatus;

import java.time.LocalDate;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long>,
        JpaSpecificationExecutor<Reservation> {

    long countByUser_IdAndStatus(
            Long userId,
            ReservationStatus status
    );

    boolean existsByVehicle_IdAndStatus(
            Long vehicleId,
            ReservationStatus status
    );

    @Query("""
            SELECT COUNT(r) > 0
            FROM Reservation r
            WHERE r.vehicle.id = :vehicleId
            AND r.status = projekat.voznipark2.model.enums.ReservationStatus.ACTIVE
            AND r.startDate < :endDate
            AND r.endDate > :startDate
            """)
    boolean hasOverlappingReservation(
            @Param("vehicleId") Long vehicleId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Reservation> findLockedById(Long id);

    @Override
    @EntityGraph(attributePaths = {"user", "vehicle"})
    Page<Reservation> findAll(
            Specification<Reservation> specification,
            Pageable pageable
    );
}