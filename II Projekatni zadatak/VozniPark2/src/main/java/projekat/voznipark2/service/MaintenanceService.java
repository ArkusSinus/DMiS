package projekat.voznipark2.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import projekat.voznipark2.dto.VehicleServiceRecordMapper;
import projekat.voznipark2.dto.VehicleServiceRecordResponse;
import projekat.voznipark2.exception.BadRequestException;
import projekat.voznipark2.exception.ConflictException;
import projekat.voznipark2.exception.NotFoundException;
import projekat.voznipark2.model.Vehicle;
import projekat.voznipark2.model.VehicleServiceRecord;
import projekat.voznipark2.model.enums.ServiceStatus;
import projekat.voznipark2.model.enums.VehicleStatus;
import projekat.voznipark2.repository.VehicleRepository;
import projekat.voznipark2.repository.VehicleServiceRecordRepository;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class MaintenanceService {

    private final VehicleServiceRecordRepository serviceRecordRepository;
    private final VehicleRepository vehicleRepository;

    public MaintenanceService(
            VehicleServiceRecordRepository serviceRecordRepository,
            VehicleRepository vehicleRepository
    ) {
        this.serviceRecordRepository = serviceRecordRepository;
        this.vehicleRepository = vehicleRepository;
    }

    public List<VehicleServiceRecordResponse> findAll(
            ServiceStatus status,
            int page,
            int size
    ) {

        if (page < 0 || size < 1 || size > 100) {
            throw new BadRequestException(
                    "Neispravni parametri paginacije."
            );
        }

        Specification<VehicleServiceRecord> specification =
                (root, query, cb) -> cb.conjunction();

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

        return serviceRecordRepository.findAll(specification, pageable)
                .map(VehicleServiceRecordMapper::toResponse)
                .getContent();
    }

    @Transactional
    public VehicleServiceRecordResponse complete(Long id) {

        if (id == null || id <= 0) {
            throw new BadRequestException(
                    "Neispravan ID servisa."
            );
        }

        VehicleServiceRecord record =
                serviceRecordRepository.findLockedById(id)
                        .orElseThrow(() -> new NotFoundException(
                                "Servis nije pronadjen."
                        ));

        if (record.getStatus() != ServiceStatus.PENDING) {
            throw new ConflictException(
                    "Servis je vec zavrsen."
            );
        }

        Vehicle vehicle = vehicleRepository.findLockedById(
                record.getVehicle().getId()
        ).orElseThrow(() -> new NotFoundException(
                "Vozilo nije pronadjeno."
        ));

        if (vehicle.getStatus() != VehicleStatus.IN_SERVICE) {
            throw new ConflictException(
                    "Vozilo nije na servisu."
            );
        }

        vehicle.setLastServiceKm(vehicle.getKilometers());
        vehicle.setStatus(VehicleStatus.AVAILABLE);

        record.setStatus(ServiceStatus.COMPLETED);
        record.setCompletedDate(LocalDate.now());

        return VehicleServiceRecordMapper.toResponse(record);
    }
}