package projekat.dto;

import projekat.model.VehicleServiceRecord;

public final class VehicleServiceRecordMapper {

    private VehicleServiceRecordMapper() {
    }

    public static VehicleServiceRecordResponse toResponse(VehicleServiceRecord record) {

        return new VehicleServiceRecordResponse(
                record.getId(),
                record.getVehicleId(),
                record.getServiceDate(),
                record.getKilometers(),
                record.getStatus(),
                record.getCompletedDate()
        );
    }
}