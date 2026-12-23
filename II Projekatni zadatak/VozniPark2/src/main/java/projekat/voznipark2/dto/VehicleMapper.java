package projekat.voznipark2.dto;

import projekat.voznipark2.model.Vehicle;

public final class VehicleMapper {

    private VehicleMapper() {
    }

    public static VehicleResponse toResponse(Vehicle vehicle) {

        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getRegistrationNumber(),
                vehicle.getBrand(),
                vehicle.getModel(),
                vehicle.getCategory(),
                vehicle.getStatus(),
                vehicle.getKilometers(),
                vehicle.getLastServiceKm(),
                vehicle.getKilometers() - vehicle.getLastServiceKm()
        );
    }
}