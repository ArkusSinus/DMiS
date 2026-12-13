package projekat.service;

import projekat.config.BusinessRules;
import projekat.dao.ReservationDAO;
import projekat.dao.UserDAO;
import projekat.dao.VehicleDAO;
import projekat.dto.ReservationMapper;
import projekat.dto.ReservationRequest;
import projekat.dto.ReservationResponse;
import projekat.exception.BadRequestException;
import projekat.exception.ConflictException;
import projekat.exception.NotFoundException;
import projekat.model.Reservation;
import projekat.model.Vehicle;
import projekat.model.enums.ReservationStatus;
import projekat.model.enums.VehicleStatus;

import java.time.LocalDate;
import java.time.DayOfWeek;
import java.time.temporal.ChronoUnit;
import java.util.List;

public class ReservationService {

    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final VehicleDAO vehicleDAO = new VehicleDAO();
    private final UserDAO userDAO = new UserDAO();

    public List<ReservationResponse> findAll(Long userId, Long vehicleId, ReservationStatus status, int page, int size) {

        if (page < 0 || size < 1 || size > 100) {
            throw new BadRequestException("Neispravni parametri paginacije.");
        }

        if ((userId != null && userId <= 0)
                || (vehicleId != null && vehicleId <= 0)) {
            throw new BadRequestException("Neispravan ID filtera.");
        }

        return TransactionManager.execute(connection ->

                reservationDAO.findAll(
                                connection,
                                userId,
                                vehicleId,
                                status,
                                page,
                                size
                        )
                        .stream()
                        .map(ReservationMapper::toResponse)
                        .toList()
        );
    }

    public ReservationResponse findById(Long id) {

        if (id == null || id <= 0) {
            throw new BadRequestException("Neispravan ID rezervacije.");
        }

        return TransactionManager.execute(connection -> {

            Reservation reservation = reservationDAO.findById(connection, id)
                    .orElseThrow(() -> new NotFoundException(
                            "Rezervacija nije pronadjena."
                    ));

            return ReservationMapper.toResponse(reservation);
        });
    }

    public ReservationResponse create(ReservationRequest request) {

        validateRequest(request);

        return TransactionManager.execute(connection -> {

            // Zakljucavanje korisnika
            if (!userDAO.lockUser(connection, request.getUserId())) {
                throw new NotFoundException("Korisnik nije pronadjen.");
            }

            // Zakljucavanje vozila
            vehicleDAO.lockVehicle(connection, request.getVehicleId());

            Vehicle vehicle = vehicleDAO.findById(
                    connection,
                    request.getVehicleId()
            ).orElseThrow(() -> new NotFoundException(
                    "Vozilo nije pronadjeno."
            ));

            // Provera statusa vozila
            if (vehicle.getStatus() == VehicleStatus.IN_SERVICE
                    || vehicle.getStatus() == VehicleStatus.RETIRED) {

                throw new ConflictException(
                        "Vozilo trenutno nije moguce rezervisati."
                );
            }

            // Provera broja aktivnih rezervacija
            int activeReservations = reservationDAO.countActiveByUser(
                    connection,
                    request.getUserId()
            );

            if (activeReservations >= BusinessRules.MAX_ACTIVE_RESERVATIONS) {

                throw new ConflictException(
                        "Korisnik vec ima maksimalan broj aktivnih rezervacija."
                );
            }

            // Provera preklapanja termina
            boolean overlapping = reservationDAO.hasOverlappingReservation(
                    connection,
                    request.getVehicleId(),
                    request.getStartDate(),
                    request.getEndDate()
            );

            if (overlapping) {
                throw new ConflictException(
                        "Vozilo je vec rezervisano u trazenom terminu."
                );
            }

            Reservation reservation = new Reservation();

            reservation.setUserId(request.getUserId());
            reservation.setVehicleId(request.getVehicleId());
            reservation.setStartDate(request.getStartDate());
            reservation.setEndDate(request.getEndDate());
            reservation.setStatus(ReservationStatus.ACTIVE);

            reservationDAO.save(connection, reservation);

            return ReservationMapper.toResponse(reservation);
        });
    }

    private void validateRequest(ReservationRequest request) {

        if (request == null) {
            throw new BadRequestException("Podaci o rezervaciji nisu prosledjeni.");
        }

        if (request.getUserId() == null || request.getUserId() <= 0) {
            throw new BadRequestException("Neispravan ID korisnika.");
        }

        if (request.getVehicleId() == null || request.getVehicleId() <= 0) {
            throw new BadRequestException("Neispravan ID vozila.");
        }

        if (request.getStartDate() == null || request.getEndDate() == null) {
            throw new BadRequestException("Datumi rezervacije su obavezni.");
        }

        if (request.getStartDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Rezervacija ne moze poceti u proslosti.");
        }

        if (!request.getEndDate().isAfter(request.getStartDate())) {
            throw new BadRequestException("Datum zavrsetka mora biti nakon pocetka rezervacije.");
        }

        long duration = ChronoUnit.DAYS.between(
                request.getStartDate(),
                request.getEndDate()
        );

        if (duration > BusinessRules.MAX_RESERVATION_DAYS) {

            throw new BadRequestException(
                    "Rezervacija moze trajati najvise "
                            + BusinessRules.MAX_RESERVATION_DAYS
                            + " dana."
            );
        }

        if (!BusinessRules.WEEKEND_ALLOWED) {

            for (LocalDate date = request.getStartDate();
                 date.isBefore(request.getEndDate());
                 date = date.plusDays(1)) {

                if (date.getDayOfWeek() == DayOfWeek.SATURDAY
                        || date.getDayOfWeek() == DayOfWeek.SUNDAY) {

                    throw new BadRequestException(
                            "Rezervacije tokom vikenda nisu dozvoljene."
                    );
                }
            }
        }
    }
}