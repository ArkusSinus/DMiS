package projekat.service;

import projekat.config.BusinessRules;
import projekat.config.DatabaseConnection;
import projekat.dao.VehicleDAO;
import projekat.dao.VehicleServiceRecordDAO;
import projekat.dto.VehicleMapper;
import projekat.dto.VehicleRequest;
import projekat.dto.VehicleResponse;
import projekat.exception.BadRequestException;
import projekat.exception.ConflictException;
import projekat.exception.NotFoundException;
import projekat.model.Vehicle;
import projekat.model.enums.VehicleCategory;
import projekat.model.enums.VehicleStatus;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class VehicleService {

    private final VehicleDAO vehicleDAO = new VehicleDAO();
    private final VehicleServiceRecordDAO serviceDAO = new VehicleServiceRecordDAO();

    public List<VehicleResponse> findAll(VehicleStatus status, VehicleCategory category, int page, int size) {

        if (page < 0 || size < 1 || size > 100) {
            throw new BadRequestException("Neispravni parametri paginacije.");
        }

        return executeTransaction(connection ->
                vehicleDAO.findAll(connection, status, category, page, size)
                        .stream()
                        .map(VehicleMapper::toResponse)
                        .toList()
        );
    }

    public VehicleResponse findById(Long id) {

        return executeTransaction(connection ->
                VehicleMapper.toResponse(getVehicle(connection, id))
        );
    }

    public VehicleResponse create(VehicleRequest request) {

        validateRequest(request);

        return executeTransaction(connection -> {

            vehicleDAO.lockFleet(connection);

            if (vehicleDAO.count(connection) >= BusinessRules.MAX_FLEET_SIZE) {
                throw new ConflictException("Dostignut je maksimalan broj vozila.");
            }

            if (vehicleDAO.existsByRegistrationNumber(connection, request.getRegistrationNumber().trim())) {
                throw new ConflictException("Vozilo sa tom registracijom vec postoji.");
            }

            Vehicle vehicle = new Vehicle();

            applyRequest(vehicle, request);
            vehicle.setStatus(VehicleStatus.AVAILABLE);

            boolean needsService = needsService(vehicle);

            if (needsService) {
                vehicle.setStatus(VehicleStatus.IN_SERVICE);
            }

            vehicleDAO.save(connection, vehicle);

            if (needsService) {
                serviceDAO.createPendingService(connection, vehicle.getId(), vehicle.getKilometers());
            }

            return VehicleMapper.toResponse(vehicle);
        });
    }

    public VehicleResponse update(Long id, VehicleRequest request) {

        validateRequest(request);

        return executeTransaction(connection -> {

            vehicleDAO.lockVehicle(connection, id);

            Vehicle vehicle = getVehicle(connection, id);

            if (vehicleDAO.existsByRegistrationNumberExcludingId(connection, request.getRegistrationNumber().trim(), id)) {
                throw new ConflictException("Registracija je vec zauzeta.");
            }

            boolean kilometersChanged =
                    request.getKilometers() != vehicle.getKilometers()
                            || request.getLastServiceKm() != vehicle.getLastServiceKm();

            if (kilometersChanged &&
                    (vehicle.getStatus() != VehicleStatus.AVAILABLE
                            || vehicleDAO.hasActiveReservations(connection, id))) {

                throw new ConflictException("Kilometraza vozila trenutno ne moze biti izmenjena.");
            }

            if (request.getKilometers() < vehicle.getKilometers()) {
                throw new BadRequestException("Nova kilometraza ne moze biti manja od trenutne.");
            }

            applyRequest(vehicle, request);

            boolean sendToService =
                    vehicle.getStatus() == VehicleStatus.AVAILABLE
                            && needsService(vehicle);

            if (sendToService) {

                if (vehicleDAO.hasActiveReservations(connection, id)) {
                    throw new ConflictException("Vozilo ima aktivne rezervacije.");
                }

                vehicle.setStatus(VehicleStatus.IN_SERVICE);
            }

            if (!vehicleDAO.update(connection, vehicle)) {
                throw new ConflictException("Vozilo je u medjuvremenu izmenjeno.");
            }

            if (sendToService) {
                serviceDAO.createPendingService(connection, id, vehicle.getKilometers());
            }

            return VehicleMapper.toResponse(vehicle);
        });
    }

    public void delete(Long id) {

        executeTransaction(connection -> {

            vehicleDAO.lockFleet(connection);
            vehicleDAO.lockVehicle(connection, id);

            Vehicle vehicle = getVehicle(connection, id);

            if (vehicle.getStatus() == VehicleStatus.IN_USE
                    || vehicle.getStatus() == VehicleStatus.IN_SERVICE
                    || vehicleDAO.hasActiveReservations(connection, id)) {

                throw new ConflictException("Vozilo trenutno ne moze biti obrisano.");
            }

            vehicleDAO.delete(connection, id);

            return null;
        });
    }

    private Vehicle getVehicle(Connection connection, Long id) throws SQLException {

        if (id == null || id <= 0) {
            throw new BadRequestException("Neispravan ID vozila.");
        }

        return vehicleDAO.findById(connection, id)
                .orElseThrow(() -> new NotFoundException("Vozilo nije pronadjeno."));
    }

    private void applyRequest(Vehicle vehicle, VehicleRequest request) {

        vehicle.setRegistrationNumber(request.getRegistrationNumber().trim());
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

    private void validateRequest(VehicleRequest request) {

        if (request == null) {
            throw new BadRequestException("Podaci o vozilu nisu prosledjeni.");
        }

        validateText(request.getRegistrationNumber(), 30, "Registracija");
        validateText(request.getBrand(), 80, "Marka");
        validateText(request.getModel(), 80, "Model");

        if (request.getCategory() == null) {
            throw new BadRequestException("Kategorija je obavezna.");
        }

        if (request.getKilometers() == null || request.getKilometers() < 0) {
            throw new BadRequestException("Neispravna kilometraza.");
        }

        if (request.getLastServiceKm() == null || request.getLastServiceKm() < 0) {
            throw new BadRequestException("Neispravna kilometraza poslednjeg servisa.");
        }

        if (request.getLastServiceKm() > request.getKilometers()) {
            throw new BadRequestException("Kilometraza poslednjeg servisa je veca od trenutne kilometraze.");
        }
    }

    private void validateText(String value, int maxLength, String fieldName) {

        if (value == null || value.isBlank() || value.trim().length() > maxLength) {
            throw new BadRequestException("Neispravno polje: " + fieldName);
        }
    }

    private <T> T executeTransaction(TransactionOperation<T> operation) {

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            connection.setAutoCommit(false);

            try {

                T result = operation.execute(connection);

                connection.commit();

                return result;

            } catch (SQLException | RuntimeException e) {

                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    e.addSuppressed(rollbackException);
                }

                throw e;
            }

        } catch (SQLException e) {

            if (e.getErrorCode() == 1062) {
                throw new ConflictException("Podatak sa istom jedinstvenom vrednoscu vec postoji.");
            }

            if (e.getErrorCode() == 1451) {
                throw new ConflictException("Vozilo ima povezane rezervacije ili servise.");
            }

            throw new RuntimeException("Greska prilikom rada sa bazom.", e);
        }
    }

    @FunctionalInterface
    private interface TransactionOperation<T> {

        T execute(Connection connection) throws SQLException;
    }
}