package projekat.voznipark2.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import projekat.voznipark2.model.enums.VehicleCategory;

public class VehicleRequest {

    @NotBlank(message = "Registracija je obavezna.")
    @Size(max = 30, message = "Registracija moze imati najvise 30 karaktera.")
    private String registrationNumber;

    @NotBlank(message = "Marka vozila je obavezna.")
    @Size(max = 80, message = "Marka moze imati najvise 80 karaktera.")
    private String brand;

    @NotBlank(message = "Model vozila je obavezan.")
    @Size(max = 80, message = "Model moze imati najvise 80 karaktera.")
    private String model;

    @NotNull(message = "Kategorija vozila je obavezna.")
    private VehicleCategory category;

    @NotNull(message = "Kilometraza je obavezna.")
    @PositiveOrZero(message = "Kilometraza ne moze biti negativna.")
    private Integer kilometers;

    @NotNull(message = "Kilometraza poslednjeg servisa je obavezna.")
    @PositiveOrZero(message = "Kilometraza poslednjeg servisa ne moze biti negativna.")
    private Integer lastServiceKm;

    public VehicleRequest() {
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public VehicleCategory getCategory() {
        return category;
    }

    public void setCategory(VehicleCategory category) {
        this.category = category;
    }

    public Integer getKilometers() {
        return kilometers;
    }

    public void setKilometers(Integer kilometers) {
        this.kilometers = kilometers;
    }

    public Integer getLastServiceKm() {
        return lastServiceKm;
    }

    public void setLastServiceKm(Integer lastServiceKm) {
        this.lastServiceKm = lastServiceKm;
    }
}