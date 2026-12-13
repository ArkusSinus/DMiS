package projekat.dto;

import projekat.model.enums.ReservationStatus;

import java.time.LocalDate;

public record ReservationResponse(
        Long id,
        Long userId,
        Long vehicleId,
        LocalDate startDate,
        LocalDate endDate,
        ReservationStatus status,
        Integer returnedKm,
        long durationDays
) {
}