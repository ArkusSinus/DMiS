package projekat.dto;

import projekat.model.enums.VehicleCategory;

public class VehicleRequest {

    private String registrationNumber;
    private String brand;
    private String model;
    private VehicleCategory category;
    private Integer kilometers;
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