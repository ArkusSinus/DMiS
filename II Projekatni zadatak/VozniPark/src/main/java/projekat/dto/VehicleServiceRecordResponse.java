package projekat.dto;

import projekat.model.enums.ServiceStatus;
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