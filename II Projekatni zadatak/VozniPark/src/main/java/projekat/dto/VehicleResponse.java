package projekat.dto;

import projekat.model.enums.VehicleCategory;
import projekat.model.enums.VehicleStatus;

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