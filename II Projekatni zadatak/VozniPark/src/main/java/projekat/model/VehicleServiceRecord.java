package projekat.model;

import projekat.model.enums.ServiceStatus;
import java.time.LocalDate;

public class VehicleServiceRecord {

    private Long id;
    private Long vehicleId;
    private LocalDate serviceDate;
    private int kilometers;
    private ServiceStatus status;
    private LocalDate completedDate;

    public VehicleServiceRecord() {
    }

    public VehicleServiceRecord(Long id, Long vehicleId, LocalDate serviceDate, int kilometers, ServiceStatus status, LocalDate completedDate) {
        this.id = id;
        this.vehicleId = vehicleId;
        this.serviceDate = serviceDate;
        this.kilometers = kilometers;
        this.status = status;
        this.completedDate = completedDate;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getVehicleId() {
        return vehicleId;
    }

    public void setVehicleId(Long vehicleId) {
        this.vehicleId = vehicleId;
    }

    public LocalDate getServiceDate() {
        return serviceDate;
    }

    public void setServiceDate(LocalDate serviceDate) {
        this.serviceDate = serviceDate;
    }

    public int getKilometers() {
        return kilometers;
    }

    public void setKilometers(int kilometers) {
        this.kilometers = kilometers;
    }

    public ServiceStatus getStatus() {
        return status;
    }

    public void setStatus(ServiceStatus status) {
        this.status = status;
    }

    public LocalDate getCompletedDate() {
        return completedDate;
    }

    public void setCompletedDate(LocalDate completedDate) {
        this.completedDate = completedDate;
    }

    @Override
    public String toString() {
        return "VehicleServiceRecord{" +
                "id=" + id +
                ", vehicleId=" + vehicleId +
                ", serviceDate=" + serviceDate +
                ", kilometers=" + kilometers +
                ", status=" + status +
                ", completedDate=" + completedDate +
                '}';
    }
}