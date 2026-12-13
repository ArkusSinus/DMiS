package projekat.model;

import projekat.model.enums.VehicleCategory;
import projekat.model.enums.VehicleStatus;

public class Vehicle {

    private Long id;
    private String registrationNumber;
    private String brand;
    private String model;
    private VehicleCategory category;
    private VehicleStatus status;
    private int kilometers;
    private int lastServiceKm;
    private long version;

    public Vehicle() {
    }

    public Vehicle(Long id, String registrationNumber, String brand, String model, VehicleCategory category, VehicleStatus status, int kilometers, int lastServiceKm, long version) {
        this.id = id;
        this.registrationNumber = registrationNumber;
        this.brand = brand;
        this.model = model;
        this.category = category;
        this.status = status;
        this.kilometers = kilometers;
        this.lastServiceKm = lastServiceKm;
        this.version = version;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public VehicleStatus getStatus() {
        return status;
    }

    public void setStatus(VehicleStatus status) {
        this.status = status;
    }

    public int getKilometers() {
        return kilometers;
    }

    public void setKilometers(int kilometers) {
        this.kilometers = kilometers;
    }

    public int getLastServiceKm() {
        return lastServiceKm;
    }

    public void setLastServiceKm(int lastServiceKm) {
        this.lastServiceKm = lastServiceKm;
    }

    public long getVersion() {
        return version;
    }

    public void setVersion(long version) {
        this.version = version;
    }

    @Override
    public String toString() {
        return "Vehicle{" +
                "id=" + id +
                ", registrationNumber='" + registrationNumber + '\'' +
                ", brand='" + brand + '\'' +
                ", model='" + model + '\'' +
                ", category=" + category +
                ", status=" + status +
                ", kilometers=" + kilometers +
                ", lastServiceKm=" + lastServiceKm +
                ", version=" + version +
                '}';
    }
}