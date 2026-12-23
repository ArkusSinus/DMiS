package projekat.voznipark2.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import projekat.voznipark2.model.Reservation;
import projekat.voznipark2.model.User;
import projekat.voznipark2.model.Vehicle;
import projekat.voznipark2.model.enums.ReservationStatus;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class ReservationRepositoryTest {

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    private Reservation createReservation() {

        User user = userRepository.findById(1L).orElseThrow();

        Vehicle vehicle = vehicleRepository.findById(1L).orElseThrow();

        Reservation reservation = new Reservation();

        reservation.setUser(user);
        reservation.setVehicle(vehicle);
        reservation.setStartDate(LocalDate.now().plusDays(5));
        reservation.setEndDate(LocalDate.now().plusDays(8));
        reservation.setStatus(ReservationStatus.ACTIVE);

        return reservationRepository.saveAndFlush(reservation);
    }

    @Test
    void shouldSaveReservation() {

        Reservation reservation = createReservation();

        assertNotNull(reservation.getId());

        assertEquals(
                ReservationStatus.ACTIVE,
                reservation.getStatus()
        );

        assertEquals(1L, reservation.getUser().getId());
        assertEquals(1L, reservation.getVehicle().getId());
    }

    @Test
    void shouldDetectOverlappingReservation() {

        createReservation();

        boolean overlapping =
                reservationRepository.hasOverlappingReservation(
                        1L,
                        LocalDate.now().plusDays(6),
                        LocalDate.now().plusDays(9)
                );

        assertTrue(overlapping);
    }

    @Test
    void shouldAllowNonOverlappingReservation() {

        createReservation();

        boolean overlapping =
                reservationRepository.hasOverlappingReservation(
                        1L,
                        LocalDate.now().plusDays(10),
                        LocalDate.now().plusDays(12)
                );

        assertFalse(overlapping);
    }

    @Test
    void shouldAllowReservationStartingOnEndDate() {

        createReservation();

        boolean overlapping =
                reservationRepository.hasOverlappingReservation(
                        1L,
                        LocalDate.now().plusDays(8),
                        LocalDate.now().plusDays(10)
                );

        assertFalse(overlapping);
    }

    @Test
    void shouldCountActiveReservationsByUser() {

        createReservation();

        long count = reservationRepository.countByUser_IdAndStatus(
                1L,
                ReservationStatus.ACTIVE
        );

        assertEquals(1L, count);
    }

    @Test
    void shouldFindActiveReservationForVehicle() {

        createReservation();

        boolean exists =
                reservationRepository.existsByVehicle_IdAndStatus(
                        1L,
                        ReservationStatus.ACTIVE
                );

        assertTrue(exists);
    }

    @Test
    void shouldIgnoreCancelledReservations() {

        Reservation reservation = createReservation();

        reservation.setStatus(ReservationStatus.CANCELLED);

        reservationRepository.saveAndFlush(reservation);

        boolean overlapping =
                reservationRepository.hasOverlappingReservation(
                        1L,
                        LocalDate.now().plusDays(6),
                        LocalDate.now().plusDays(7)
                );

        assertFalse(overlapping);
    }
}