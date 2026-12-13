package projekat.rest;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import projekat.dto.VehicleServiceRecordResponse;
import projekat.exception.BadRequestException;
import projekat.model.enums.ServiceStatus;
import projekat.service.MaintenanceService;

import java.util.List;
import java.util.Locale;

@Path("/services")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Servisi", description = "Evidencija servisiranja vozila")
public class VehicleServiceResource {

    private final MaintenanceService maintenanceService = new MaintenanceService();

    @GET
    @Operation(summary = "Prikaz servisa vozila")
    public List<VehicleServiceRecordResponse> findAll(
            @QueryParam("status") String status,
            @DefaultValue("0") @QueryParam("page") String page,
            @DefaultValue("10") @QueryParam("size") String size) {

        try {

            ServiceStatus serviceStatus = null;

            if (status != null && !status.isBlank()) {
                serviceStatus = ServiceStatus.valueOf(
                        status.trim().toUpperCase(Locale.ROOT)
                );
            }

            return maintenanceService.findAll(
                    serviceStatus,
                    Integer.parseInt(page),
                    Integer.parseInt(size)
            );

        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Neispravni parametri.");
        }
    }

    @POST
    @Path("/{id}/complete")
    @Operation(summary = "Zavrsetak servisa vozila")
    public VehicleServiceRecordResponse complete(@PathParam("id") String id) {

        try {
            return maintenanceService.complete(Long.parseLong(id));
        } catch (NumberFormatException e) {
            throw new BadRequestException("Neispravan ID servisa.");
        }
    }
}