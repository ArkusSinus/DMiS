package projekat.service;

import projekat.dao.VehicleDAO;
import projekat.dao.VehicleServiceRecordDAO;
import projekat.dto.VehicleServiceRecordMapper;
import projekat.dto.VehicleServiceRecordResponse;
import projekat.exception.BadRequestException;
import projekat.exception.ConflictException;
import projekat.exception.NotFoundException;
import projekat.model.Vehicle;
import projekat.model.VehicleServiceRecord;
import projekat.model.enums.ServiceStatus;
import projekat.model.enums.VehicleStatus;

import java.util.List;

public class MaintenanceService {

    private final VehicleDAO vehicleDAO = new VehicleDAO();
    private final VehicleServiceRecordDAO serviceDAO = new VehicleServiceRecordDAO();

    public List<VehicleServiceRecordResponse> findAll(ServiceStatus status, int page, int size) {

        if (page < 0 || size < 1 || size > 100) {
            throw new BadRequestException(
                    "Neispravni parametri paginacije."
            );
        }

        return TransactionManager.execute(connection ->
                serviceDAO.findAll(connection, status, page, size)
                        .stream()
                        .map(VehicleServiceRecordMapper::toResponse)
                        .toList()
        );
    }

    public VehicleServiceRecordResponse complete(Long id) {

        if (id == null || id <= 0) {
            throw new BadRequestException("Neispravan ID servisa.");
        }

        return TransactionManager.execute(connection -> {

            VehicleServiceRecord record = serviceDAO.findById(connection, id)
                    .orElseThrow(() -> new NotFoundException(
                            "Servis nije pronadjen."
                    ));

            vehicleDAO.lockVehicle(connection, record.getVehicleId());

            record = serviceDAO.findById(connection, id)
                    .orElseThrow(() -> new NotFoundException(
                            "Servis nije pronadjen."
                    ));

            if (record.getStatus() != ServiceStatus.PENDING) {
                throw new ConflictException("Servis je vec zavrsen.");
            }

            Vehicle vehicle = vehicleDAO.findById(
                    connection, record.getVehicleId()
            ).orElseThrow(() -> new NotFoundException(
                    "Vozilo nije pronadjeno."
            ));

            if (vehicle.getStatus() != VehicleStatus.IN_SERVICE) {
                throw new ConflictException("Vozilo nije na servisu.");
            }

            vehicle.setLastServiceKm(vehicle.getKilometers());
            vehicle.setStatus(VehicleStatus.AVAILABLE);

            if (!vehicleDAO.update(connection, vehicle)) {
                throw new ConflictException(
                        "Vozilo je u medjuvremenu izmenjeno."
                );
            }

            if (!serviceDAO.complete(connection, id)) {
                throw new ConflictException(
                        "Servis nije moguce zavrsiti."
                );
            }

            return VehicleServiceRecordMapper.toResponse(
                    serviceDAO.findById(connection, id).orElseThrow()
            );
        });
    }
}