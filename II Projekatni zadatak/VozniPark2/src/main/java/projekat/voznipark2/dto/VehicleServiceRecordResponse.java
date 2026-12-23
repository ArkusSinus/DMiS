package projekat.voznipark2.dto;

import projekat.voznipark2.model.enums.ServiceStatus;

import java.time.LocalDate;

public record VehicleServiceRecordResponse(
        Long id,
        Long vehicleId,
        LocalDate serviceDate,
        int kilometers,
        ServiceStatus status,
        LocalDate completedDate
) {
}