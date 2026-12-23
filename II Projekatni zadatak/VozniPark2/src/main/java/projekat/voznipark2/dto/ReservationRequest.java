package projekat.voznipark2.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public class ReservationRequest {

    @NotNull(message = "ID korisnika je obavezan.")
    @Positive(message = "ID korisnika mora biti pozitivan.")
    private Long userId;

    @NotNull(message = "ID vozila je obavezan.")
    @Positive(message = "ID vozila mora biti pozitivan.")
    private Long vehicleId;

    @NotNull(message = "Datum pocetka rezervacije je obavezan.")
    @FutureOrPresent(message = "Rezervacija ne moze poceti u proslosti.")
    private LocalDate startDate;

    @NotNull(message = "Datum zavrsetka rezervacije je obavezan.")
    private LocalDate endDate;

    public ReservationRequest() {
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }
}