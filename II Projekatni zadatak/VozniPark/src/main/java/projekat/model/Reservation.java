package projekat.model;

import projekat.model.enums.ReservationStatus;
import java.time.LocalDate;

public class Reservation {

    private Long id;
    private Long userId;
    private Long vehicleId;
    private LocalDate startDate;
    private LocalDate endDate;
    private ReservationStatus status;
    private Integer returnedKm;

    public Reservation() {
    }

    public Reservation(Long id, Long userId, Long vehicleId, LocalDate startDate, LocalDate endDate, ReservationStatus status, Integer returnedKm) {
        this.id = id;
        this.userId = userId;
        this.vehicleId = vehicleId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = status;
        this.returnedKm = returnedKm;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public ReservationStatus getStatus() {
        return status;
    }

    public void setStatus(ReservationStatus status) {
        this.status = status;
    }

    public Integer getReturnedKm() {
        return returnedKm;
    }

    public void setReturnedKm(Integer returnedKm) {
        this.returnedKm = returnedKm;
    }

    @Override
    public String toString() {
        return "Reservation{" +
                "id=" + id +
                ", userId=" + userId +
                ", vehicleId=" + vehicleId +
                ", startDate=" + startDate +
                ", endDate=" + endDate +
                ", status=" + status +
                ", returnedKm=" + returnedKm +
                '}';
    }
}