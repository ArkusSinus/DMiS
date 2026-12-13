package projekat.rest;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.UriInfo;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import projekat.dto.VehicleRequest;
import projekat.dto.VehicleResponse;
import projekat.exception.BadRequestException;
import projekat.model.enums.VehicleCategory;
import projekat.model.enums.VehicleStatus;
import projekat.service.VehicleService;

import java.util.List;
import java.util.Locale;

@Path("/vehicles")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Vozila", description = "Upravljanje voznim parkom")
public class VehicleResource {

    private final VehicleService vehicleService = new VehicleService();

    @GET
    @Operation(summary = "Prikaz svih vozila")
    public List<VehicleResponse> findAll(
            @QueryParam("status") String status,
            @QueryParam("category") String category,
            @DefaultValue("0") @QueryParam("page") String page,
            @DefaultValue("10") @QueryParam("size") String size) {

        return vehicleService.findAll(
                parseEnum(VehicleStatus.class, status),
                parseEnum(VehicleCategory.class, category),
                parseInteger(page),
                parseInteger(size)
        );
    }

    @GET
    @Path("/{id}")
    @Operation(summary = "Prikaz vozila po ID-u")
    public VehicleResponse findById(@PathParam("id") String id) {

        return vehicleService.findById(parseId(id));
    }

    @POST
    @Operation(summary = "Dodavanje novog vozila")
    public Response create(VehicleRequest request, @Context UriInfo uriInfo) {

        VehicleResponse response = vehicleService.create(request);

        return Response.created(
                uriInfo.getAbsolutePathBuilder()
                        .path(response.id().toString())
                        .build()
        ).entity(response).build();
    }

    @PUT
    @Path("/{id}")
    @Operation(summary = "Izmena postojeceg vozila")
    public VehicleResponse update(@PathParam("id") String id, VehicleRequest request) {

        return vehicleService.update(parseId(id), request);
    }

    @DELETE
    @Path("/{id}")
    @Operation(summary = "Brisanje vozila")
    public Response delete(@PathParam("id") String id) {

        vehicleService.delete(parseId(id));

        return Response.noContent().build();
    }

    private int parseInteger(String value) {

        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new BadRequestException("Neispravan numericki parametar.");
        }
    }

    private Long parseId(String value) {

        try {
            long id = Long.parseLong(value);

            if (id <= 0) {
                throw new BadRequestException("Neispravan ID vozila.");
            }

            return id;

        } catch (NumberFormatException e) {
            throw new BadRequestException("Neispravan ID vozila.");
        }
    }

    private <T extends Enum<T>> T parseEnum(Class<T> enumClass, String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return Enum.valueOf(
                    enumClass,
                    value.trim().toUpperCase(Locale.ROOT)
            );

        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Neispravna vrednost filtera: " + value);
        }
    }
}