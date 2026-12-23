package projekat.voznipark2.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import projekat.voznipark2.config.BusinessRules;
import projekat.voznipark2.config.ReservationConfig;
import projekat.voznipark2.dto.ReservationMapper;
import projekat.voznipark2.dto.ReservationRequest;
import projekat.voznipark2.dto.ReservationResponse;
import projekat.voznipark2.dto.ReturnVehicleRequest;
import projekat.voznipark2.exception.BadRequestException;
import projekat.voznipark2.exception.ConflictException;
import projekat.voznipark2.exception.NotFoundException;
import projekat.voznipark2.model.Reservation;
import projekat.voznipark2.model.User;
import projekat.voznipark2.model.Vehicle;
import projekat.voznipark2.model.VehicleServiceRecord;
import projekat.voznipark2.model.enums.LockingMode;
import projekat.voznipark2.model.enums.ReservationStatus;
import projekat.voznipark2.model.enums.ServiceStatus;
import projekat.voznipark2.model.enums.VehicleStatus;
import projekat.voznipark2.repository.ReservationRepository;
import projekat.voznipark2.repository.UserRepository;
import projekat.voznipark2.repository.VehicleRepository;
import projekat.voznipark2.repository.VehicleServiceRecordRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;
    private final VehicleServiceRecordRepository serviceRecordRepository;
    private final ReservationConfig reservationConfig;
    private final EntityManager entityManager;

    public ReservationService(
            ReservationRepository reservationRepository,
            VehicleRepository vehicleRepository,
            UserRepository userRepository,
            VehicleServiceRecordRepository serviceRecordRepository,
            ReservationConfig reservationConfig,
            EntityManager entityManager
    ) {
        this.reservationRepository = reservationRepository;
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.reservationConfig = reservationConfig;
        this.entityManager = entityManager;
    }

    public List<ReservationResponse> findAll(
            Long userId,
            Long vehicleId,
            ReservationStatus status,
            int page,
            int size
    ) {

        if (page < 0 || size < 1 || size > 100) {
            throw new BadRequestException(
                    "Neispravni parametri paginacije."
            );
        }

        if ((userId != null && userId <= 0)
                || (vehicleId != null && vehicleId <= 0)) {
            throw new BadRequestException(
                    "Neispravan ID filtera."
            );
        }

        Specification<Reservation> specification =
                (root, query, cb) -> cb.conjunction();

        if (userId != null) {
            specification = specification.and(
                    (root, query, cb) ->
                            cb.equal(root.get("user").get("id"), userId)
            );
        }

        if (vehicleId != null) {
            specification = specification.and(
                    (root, query, cb) ->
                            cb.equal(root.get("vehicle").get("id"), vehicleId)
            );
        }

        if (status != null) {
            specification = specification.and(
                    (root, query, cb) ->
                            cb.equal(root.get("status"), status)
            );
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by("id").ascending()
        );

        return reservationRepository.findAll(specification, pageable)
                .map(ReservationMapper::toResponse)
                .getContent();
    }

    public ReservationResponse findById(Long id) {

        validateId(id);

        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Rezervacija nije pronadjena."
                ));

        return ReservationMapper.toResponse(reservation);
    }

    @Transactional
    public ReservationResponse create(ReservationRequest request) {

        validateReservationDates(request);

        LockingMode mode = reservationConfig.getLockingMode();

        User user = getUser(request.getUserId(), mode);

        Vehicle vehicle = getVehicle(request.getVehicleId(), mode);

        validateVehicleAvailability(vehicle);

        long activeReservations =
                reservationRepository.countByUser_IdAndStatus(
                        user.getId(),
                        ReservationStatus.ACTIVE
                );

        if (activeReservations >= BusinessRules.MAX_ACTIVE_RESERVATIONS) {
            throw new ConflictException(
                    "Korisnik vec ima maksimalan broj aktivnih rezervacija."
            );
        }

        boolean overlapping =
                reservationRepository.hasOverlappingReservation(
                        vehicle.getId(),
                        request.getStartDate(),
                        request.getEndDate()
                );

        if (overlapping) {
            throw new ConflictException(
                    "Vozilo je vec rezervisano u trazenom terminu."
            );
        }

        if (mode == LockingMode.OPTIMISTIC) {

            entityManager.lock(
                    user,
                    LockModeType.OPTIMISTIC_FORCE_INCREMENT
            );

            entityManager.lock(
                    vehicle,
                    LockModeType.OPTIMISTIC_FORCE_INCREMENT
            );
        }

        Reservation reservation = new Reservation();

        reservation.setUser(user);
        reservation.setVehicle(vehicle);
        reservation.setStartDate(request.getStartDate());
        reservation.setEndDate(request.getEndDate());
        reservation.setStatus(ReservationStatus.ACTIVE);

        reservationRepository.save(reservation);

        return ReservationMapper.toResponse(reservation);
    }

    @Transactional
    public ReservationResponse cancel(Long id) {

        Reservation reservation = getLockedReservation(id);

        if (reservation.getStatus() != ReservationStatus.ACTIVE) {
            throw new ConflictException(
                    "Samo aktivna rezervacija moze biti otkazana."
            );
        }

        reservation.setStatus(ReservationStatus.CANCELLED);

        return ReservationMapper.toResponse(reservation);
    }

    @Transactional
    public ReservationResponse returnVehicle(
            Long id,
            ReturnVehicleRequest request
    ) {

        Reservation reservation = getLockedReservation(id);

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

        Vehicle vehicle = vehicleRepository.findLockedById(
                reservation.getVehicle().getId()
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

        if (needsService) {
            createPendingService(vehicle);
        }

        return ReservationMapper.toResponse(reservation);
    }

    private User getUser(Long userId, LockingMode mode) {

        if (mode == LockingMode.PESSIMISTIC) {

            return userRepository.findLockedById(userId)
                    .orElseThrow(() -> new NotFoundException(
                            "Korisnik nije pronadjen."
                    ));
        }

        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException(
                        "Korisnik nije pronadjen."
                ));
    }

    private Vehicle getVehicle(Long vehicleId, LockingMode mode) {

        if (mode == LockingMode.PESSIMISTIC) {

            return vehicleRepository.findLockedById(vehicleId)
                    .orElseThrow(() -> new NotFoundException(
                            "Vozilo nije pronadjeno."
                    ));
        }

        return vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new NotFoundException(
                        "Vozilo nije pronadjeno."
                ));
    }

    private Reservation getLockedReservation(Long id) {

        validateId(id);

        return reservationRepository.findLockedById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Rezervacija nije pronadjena."
                ));
    }

    private void validateId(Long id) {

        if (id == null || id <= 0) {
            throw new BadRequestException(
                    "Neispravan ID rezervacije."
            );
        }
    }

    private void validateVehicleAvailability(Vehicle vehicle) {

        if (vehicle.getStatus() == VehicleStatus.IN_SERVICE
                || vehicle.getStatus() == VehicleStatus.RETIRED) {

            throw new ConflictException(
                    "Vozilo trenutno nije moguce rezervisati."
            );
        }
    }

    private void validateReservationDates(ReservationRequest request) {

        LocalDate startDate = request.getStartDate();
        LocalDate endDate = request.getEndDate();

        if (startDate.isBefore(LocalDate.now())) {
            throw new BadRequestException(
                    "Rezervacija ne moze poceti u proslosti."
            );
        }

        if (!endDate.isAfter(startDate)) {
            throw new BadRequestException(
                    "Datum zavrsetka mora biti nakon pocetka rezervacije."
            );
        }

        long duration = ChronoUnit.DAYS.between(
                startDate,
                endDate
        );

        if (duration > BusinessRules.MAX_RESERVATION_DAYS) {
            throw new BadRequestException(
                    "Rezervacija moze trajati najvise "
                            + BusinessRules.MAX_RESERVATION_DAYS
                            + " dana."
            );
        }

        if (!BusinessRules.WEEKEND_ALLOWED) {

            for (LocalDate date = startDate;
                 date.isBefore(endDate);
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

    private void createPendingService(Vehicle vehicle) {

        VehicleServiceRecord record = new VehicleServiceRecord();

        record.setVehicle(vehicle);
        record.setServiceDate(LocalDate.now());
        record.setKilometers(vehicle.getKilometers());
        record.setStatus(ServiceStatus.PENDING);

        serviceRecordRepository.save(record);
    }
}