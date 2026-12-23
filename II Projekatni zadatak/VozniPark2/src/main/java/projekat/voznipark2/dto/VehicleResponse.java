package projekat.voznipark2.dto;

import projekat.voznipark2.model.enums.VehicleCategory;
import projekat.voznipark2.model.enums.VehicleStatus;

public record VehicleResponse(
        Long id,
        String registrationNumber,
        String brand,
        String model,
        VehicleCategory category,
        VehicleStatus status,
        int kilometers,
        int lastServiceKm,
        int kilometersSinceService
) {
}