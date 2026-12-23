package projekat.voznipark2.dto;

import projekat.voznipark2.model.Reservation;

import java.time.temporal.ChronoUnit;

public final class ReservationMapper {

    private ReservationMapper() {
    }

    public static ReservationResponse toResponse(
            Reservation reservation
    ) {

        return new ReservationResponse(
                reservation.getId(),
                reservation.getUser().getId(),
                reservation.getVehicle().getId(),
                reservation.getStartDate(),
                reservation.getEndDate(),
                reservation.getStatus(),
                reservation.getReturnedKm(),
                ChronoUnit.DAYS.between(
                        reservation.getStartDate(),
                        reservation.getEndDate()
                )
        );
    }
}