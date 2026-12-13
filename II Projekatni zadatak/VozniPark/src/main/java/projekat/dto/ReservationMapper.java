package projekat.dto;

import projekat.model.Reservation;

import java.time.temporal.ChronoUnit;

public final class ReservationMapper {

    private ReservationMapper() {
    }

    public static ReservationResponse toResponse(Reservation reservation) {

        return new ReservationResponse(
                reservation.getId(),
                reservation.getUserId(),
                reservation.getVehicleId(),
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