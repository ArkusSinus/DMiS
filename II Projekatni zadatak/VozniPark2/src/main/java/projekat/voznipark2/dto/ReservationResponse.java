package projekat.voznipark2.dto;

import projekat.voznipark2.model.enums.ReservationStatus;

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