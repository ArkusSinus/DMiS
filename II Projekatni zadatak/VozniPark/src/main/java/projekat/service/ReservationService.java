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

import projekat.dao.VehicleServiceRecordDAO;
import projekat.dto.ReturnVehicleRequest;
import java.sql.Connection;
import java.sql.SQLException;

import projekat.config.ReservationConfig;
import projekat.model.enums.LockingMode;

public class ReservationService {

    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final VehicleDAO vehicleDAO = new VehicleDAO();
    private final UserDAO userDAO = new UserDAO();
    private final VehicleServiceRecordDAO serviceDAO = new VehicleServiceRecordDAO();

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

            LockingMode mode = ReservationConfig.LOCKING_MODE;

            long userVersion = -1L;

            if (mode == LockingMode.PESSIMISTIC) {

                if (!userDAO.lockUser(connection, request.getUserId())) {
                    throw new NotFoundException("Korisnik nije pronadjen.");
                }

                vehicleDAO.lockVehicle(connection, request.getVehicleId());

            } else {

                userVersion = userDAO.findVersion(
                        connection, request.getUserId()
                );

                if (userVersion == -1L) {
                    throw new NotFoundException("Korisnik nije pronadjen.");
                }
            }

            Vehicle vehicle = vehicleDAO.findById(
                    connection, request.getVehicleId()
            ).orElseThrow(() -> new NotFoundException(
                    "Vozilo nije pronadjeno."
            ));

            if (vehicle.getStatus() == VehicleStatus.IN_SERVICE
                    || vehicle.getStatus() == VehicleStatus.RETIRED) {

                throw new ConflictException(
                        "Vozilo trenutno nije moguce rezervisati."
                );
            }

            int activeReservations = reservationDAO.countActiveByUser(
                    connection, request.getUserId()
            );

            if (activeReservations >= BusinessRules.MAX_ACTIVE_RESERVATIONS) {

                throw new ConflictException(
                        "Korisnik vec ima maksimalan broj aktivnih rezervacija."
                );
            }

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

            // Optimisticka zastita
            if (mode == LockingMode.OPTIMISTIC) {

                if (!userDAO.incrementVersion(
                        connection,
                        request.getUserId(),
                        userVersion)) {

                    throw new ConflictException(
                            "Korisnik je u medjuvremenu izmenjen."
                    );
                }

                if (!vehicleDAO.incrementVersion(
                        connection,
                        vehicle.getId(),
                        vehicle.getVersion())) {

                    throw new ConflictException(
                            "Vozilo je u medjuvremenu rezervisano ili izmenjeno."
                    );
                }
            }

            // Samo u pesimistickom rezimu takodje evidentiramo
            // promenu verzije zbog konzistentnosti podataka.
            if (mode == LockingMode.PESSIMISTIC) {

                if (!vehicleDAO.incrementVersion(
                        connection,
                        vehicle.getId(),
                        vehicle.getVersion())) {

                    throw new ConflictException(
                            "Vozilo je u medjuvremenu izmenjeno."
                    );
                }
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

    private Reservation lockReservation(Connection connection, Long id) throws SQLException {

        if (id == null || id <= 0) {
            throw new BadRequestException("Neispravan ID rezervacije.");
        }

        Reservation reservation = reservationDAO.findById(connection, id)
                .orElseThrow(() -> new NotFoundException(
                        "Rezervacija nije pronadjena."
                ));

        userDAO.lockUser(connection, reservation.getUserId());

        vehicleDAO.lockVehicle(connection, reservation.getVehicleId());

        return reservationDAO.findByIdForUpdate(connection, id)
                .orElseThrow(() -> new NotFoundException(
                        "Rezervacija nije pronadjena."
                ));
    }

    public ReservationResponse cancel(Long id) {

        return TransactionManager.execute(connection -> {

            Reservation reservation = lockReservation(connection, id);

            if (reservation.getStatus() != ReservationStatus.ACTIVE) {
                throw new ConflictException(
                        "Samo aktivna rezervacija moze biti otkazana."
                );
            }

            reservation.setStatus(ReservationStatus.CANCELLED);

            reservationDAO.update(connection, reservation);

            return ReservationMapper.toResponse(reservation);
        });
    }

    public ReservationResponse returnVehicle(Long id, ReturnVehicleRequest request) {

        if (request == null || request.getReturnedKm() == null
                || request.getReturnedKm() < 0) {

            throw new BadRequestException("Neispravna kilometraza.");
        }

        return TransactionManager.execute(connection -> {

            Reservation reservation = lockReservation(connection, id);

            if (reservation.getStatus() != ReservationStatus.ACTIVE) {
                throw new ConflictException(
                        "Rezervacija nije aktivna."
                );
            }

            if (LocalDate.now().isBefore(reservation.getStartDate())) {
                throw new ConflictException(
                        "Termin rezervacije jos nije poceo."
                );
            }

            Vehicle vehicle = vehicleDAO.findById(
                    connection, reservation.getVehicleId()
            ).orElseThrow(() -> new NotFoundException(
                    "Vozilo nije pronadjeno."
            ));

            if (vehicle.getStatus() == VehicleStatus.IN_SERVICE
                    || vehicle.getStatus() == VehicleStatus.RETIRED) {
                throw new ConflictException(
                        "Vozilo trenutno nije moguce vratiti."
                );
            }

            if (request.getReturnedKm() < vehicle.getKilometers()) {
                throw new BadRequestException(
                        "Nova kilometraza ne moze biti manja od trenutne."
                );
            }

            vehicle.setKilometers(request.getReturnedKm());

            int kilometersSinceService =
                    vehicle.getKilometers() - vehicle.getLastServiceKm();

            boolean needsService =
                    kilometersSinceService > BusinessRules.SERVICE_THRESHOLD_KM;

            vehicle.setStatus(
                    needsService
                            ? VehicleStatus.IN_SERVICE
                            : VehicleStatus.AVAILABLE
            );

            reservation.setReturnedKm(request.getReturnedKm());
            reservation.setStatus(ReservationStatus.COMPLETED);

            reservationDAO.update(connection, reservation);

            if (!vehicleDAO.update(connection, vehicle)) {
                throw new ConflictException(
                        "Vozilo je u medjuvremenu izmenjeno."
                );
            }

            if (needsService) {
                serviceDAO.createPendingService(
                        connection,
                        vehicle.getId(),
                        vehicle.getKilometers()
                );
            }

            return ReservationMapper.toResponse(reservation);
        });
    }
}