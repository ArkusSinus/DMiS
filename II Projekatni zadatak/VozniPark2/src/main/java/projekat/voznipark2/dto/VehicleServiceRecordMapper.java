package projekat.voznipark2.dto;

import projekat.voznipark2.model.VehicleServiceRecord;

public final class VehicleServiceRecordMapper {

    private VehicleServiceRecordMapper() {
    }

    public static VehicleServiceRecordResponse toResponse(
            VehicleServiceRecord record
    ) {

        return new VehicleServiceRecordResponse(
                record.getId(),
                record.getVehicle().getId(),
                record.getServiceDate(),
                record.getKilometers(),
                record.getStatus(),
                record.getCompletedDate()
        );
    }
}