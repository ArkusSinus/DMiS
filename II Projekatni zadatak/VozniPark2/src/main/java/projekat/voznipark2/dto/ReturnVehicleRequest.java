package projekat.voznipark2.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public class ReturnVehicleRequest {

    @NotNull(message = "Kilometraza je obavezna.")
    @PositiveOrZero(message = "Kilometraza ne moze biti negativna.")
    private Integer returnedKm;

    public ReturnVehicleRequest() {
    }

    public Integer getReturnedKm() {
        return returnedKm;
    }

    public void setReturnedKm(Integer returnedKm) {
        this.returnedKm = returnedKm;
    }
}