package projekat.voznipark2.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import projekat.voznipark2.config.BusinessRules;
import projekat.voznipark2.dto.VehicleMapper;
import projekat.voznipark2.dto.VehicleRequest;
import projekat.voznipark2.dto.VehicleResponse;
import projekat.voznipark2.exception.BadRequestException;
import projekat.voznipark2.exception.ConflictException;
import projekat.voznipark2.exception.NotFoundException;
import projekat.voznipark2.model.Vehicle;
import projekat.voznipark2.model.VehicleServiceRecord;
import projekat.voznipark2.model.enums.ReservationStatus;
import projekat.voznipark2.model.enums.ServiceStatus;
import projekat.voznipark2.model.enums.VehicleCategory;
import projekat.voznipark2.model.enums.VehicleStatus;
import projekat.voznipark2.repository.FleetGuardRepository;
import projekat.voznipark2.repository.ReservationRepository;
import projekat.voznipark2.repository.VehicleRepository;
import projekat.voznipark2.repository.VehicleServiceRecordRepository;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final ReservationRepository reservationRepository;
    private final VehicleServiceRecordRepository serviceRecordRepository;
    private final FleetGuardRepository fleetGuardRepository;

    public VehicleService(
            VehicleRepository vehicleRepository,
            ReservationRepository reservationRepository,
            VehicleServiceRecordRepository serviceRecordRepository,
            FleetGuardRepository fleetGuardRepository
    ) {
        this.vehicleRepository = vehicleRepository;
        this.reservationRepository = reservationRepository;
        this.serviceRecordRepository = serviceRecordRepository;
        this.fleetGuardRepository = fleetGuardRepository;
    }

    public List<VehicleResponse> findAll(
            VehicleStatus status,
            VehicleCategory category,
            int page,
            int size
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new BadRequestException(
                    "Neispravni parametri paginacije."
            );
        }

        Specification<Vehicle> specification =
                (root, query, cb) -> cb.conjunction();

        if (status != null) {
            specification = specification.and(
                    (root, query, cb) ->
                            cb.equal(root.get("status"), status)
            );
        }

        if (category != null) {
            specification = specification.and(
                    (root, query, cb) ->
                            cb.equal(root.get("category"), category)
            );
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by("id").ascending()
        );

        return vehicleRepository.findAll(specification, pageable)
                .map(VehicleMapper::toResponse)
                .getContent();
    }

    public VehicleResponse findById(Long id) {

        validateId(id);

        Vehicle vehicle = vehicleRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Vozilo nije pronadjeno."
                ));

        return VehicleMapper.toResponse(vehicle);
    }

    @Transactional
    public VehicleResponse create(VehicleRequest request) {

        validateKilometers(request);

        lockFleet();

        if (vehicleRepository.count() >= BusinessRules.MAX_FLEET_SIZE) {
            throw new ConflictException(
                    "Dostignut je maksimalan broj vozila."
            );
        }

        if (vehicleRepository.existsByRegistrationNumber(
                request.getRegistrationNumber().trim()
        )) {
            throw new ConflictException(
                    "Vozilo sa tom registracijom vec postoji."
            );
        }

        Vehicle vehicle = new Vehicle();

        applyRequest(vehicle, request);

        vehicle.setStatus(VehicleStatus.AVAILABLE);

        boolean needsService = needsService(vehicle);

        if (needsService) {
            vehicle.setStatus(VehicleStatus.IN_SERVICE);
        }

        vehicleRepository.save(vehicle);

        if (needsService) {
            createPendingService(vehicle);
        }

        return VehicleMapper.toResponse(vehicle);
    }

    @Transactional
    public VehicleResponse update(Long id, VehicleRequest request) {

        validateId(id);
        validateKilometers(request);

        Vehicle vehicle = getLockedVehicle(id);

        if (vehicleRepository.existsByRegistrationNumberAndIdNot(
                request.getRegistrationNumber().trim(), id
        )) {
            throw new ConflictException(
                    "Registracija je vec zauzeta."
            );
        }

        boolean kilometersChanged =
                request.getKilometers() != vehicle.getKilometers()
                        || request.getLastServiceKm() != vehicle.getLastServiceKm();

        if (kilometersChanged &&
                (vehicle.getStatus() != VehicleStatus.AVAILABLE
                        || hasActiveReservations(id))) {

            throw new ConflictException(
                    "Kilometraza vozila trenutno ne moze biti izmenjena."
            );
        }

        if (request.getKilometers() < vehicle.getKilometers()) {
            throw new BadRequestException(
                    "Nova kilometraza ne moze biti manja od trenutne."
            );
        }

        applyRequest(vehicle, request);

        boolean sendToService =
                vehicle.getStatus() == VehicleStatus.AVAILABLE
                        && needsService(vehicle);

        if (sendToService) {

            if (hasActiveReservations(id)) {
                throw new ConflictException(
                        "Vozilo ima aktivne rezervacije."
                );
            }

            vehicle.setStatus(VehicleStatus.IN_SERVICE);

            createPendingService(vehicle);
        }

        return VehicleMapper.toResponse(vehicle);
    }

    @Transactional
    public void delete(Long id) {

        validateId(id);

        lockFleet();

        Vehicle vehicle = getLockedVehicle(id);

        if (vehicle.getStatus() == VehicleStatus.IN_USE
                || vehicle.getStatus() == VehicleStatus.IN_SERVICE
                || hasActiveReservations(id)) {

            throw new ConflictException(
                    "Vozilo trenutno ne moze biti obrisano."
            );
        }

        vehicleRepository.delete(vehicle);
    }

    private void validateId(Long id) {

        if (id == null || id <= 0) {
            throw new BadRequestException(
                    "Neispravan ID vozila."
            );
        }
    }

    private void validateKilometers(VehicleRequest request) {

        if (request.getLastServiceKm() > request.getKilometers()) {
            throw new BadRequestException(
                    "Kilometraza poslednjeg servisa je veca od trenutne kilometraze."
            );
        }
    }

    private void lockFleet() {

        fleetGuardRepository.findLockedById(1)
                .orElseThrow(() -> new IllegalStateException(
                        "Nije pronadjen fleet_guard zapis."
                ));
    }

    private Vehicle getLockedVehicle(Long id) {

        return vehicleRepository.findLockedById(id)
                .orElseThrow(() -> new NotFoundException(
                        "Vozilo nije pronadjeno."
                ));
    }

    private boolean hasActiveReservations(Long vehicleId) {

        return reservationRepository.existsByVehicle_IdAndStatus(
                vehicleId,
                ReservationStatus.ACTIVE
        );
    }

    private void applyRequest(Vehicle vehicle, VehicleRequest request) {

        vehicle.setRegistrationNumber(
                request.getRegistrationNumber().trim()
        );

        vehicle.setBrand(request.getBrand().trim());
        vehicle.setModel(request.getModel().trim());
        vehicle.setCategory(request.getCategory());
        vehicle.setKilometers(request.getKilometers());
        vehicle.setLastServiceKm(request.getLastServiceKm());
    }

    private boolean needsService(Vehicle vehicle) {

        return vehicle.getKilometers() - vehicle.getLastServiceKm()
                > BusinessRules.SERVICE_THRESHOLD_KM;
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