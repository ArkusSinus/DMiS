package projekat.rest;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import projekat.dto.ReservationRequest;
import projekat.dto.ReservationResponse;
import projekat.exception.BadRequestException;
import projekat.model.enums.ReservationStatus;
import projekat.service.ReservationService;

import java.util.List;
import java.util.Locale;

import projekat.dto.ReturnVehicleRequest;

@Path("/reservations")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Rezervacije", description = "Upravljanje rezervacijama vozila")
public class ReservationResource {

    private final ReservationService reservationService =
            new ReservationService();

    @GET
    @Operation(summary = "Prikaz svih rezervacija")
    public List<ReservationResponse> findAll(
            @QueryParam("userId") String userId,
            @QueryParam("vehicleId") String vehicleId,
            @QueryParam("status") String status,
            @DefaultValue("0") @QueryParam("page") String page,
            @DefaultValue("10") @QueryParam("size") String size) {

        return reservationService.findAll(
                parseOptionalId(userId),
                parseOptionalId(vehicleId),
                parseStatus(status),
                parseInteger(page),
                parseInteger(size)
        );
    }

    @GET
    @Path("/{id}")
    @Operation(summary = "Prikaz rezervacije po ID-u")
    public ReservationResponse findById(@PathParam("id") String id) {

        return reservationService.findById(parseId(id));
    }

    @POST
    @Operation(summary = "Kreiranje nove rezervacije vozila")
    public Response create(ReservationRequest request, @Context UriInfo uriInfo) {

        ReservationResponse response =
                reservationService.create(request);

        return Response.created(
                uriInfo.getAbsolutePathBuilder()
                        .path(response.id().toString())
                        .build()
        ).entity(response).build();
    }

    @POST
    @Path("/{id}/cancel")
    @Operation(summary = "Otkazivanje rezervacije vozila")
    public ReservationResponse cancel(@PathParam("id") String id) {

        return reservationService.cancel(parseId(id));
    }

    @POST
    @Path("/{id}/return")
    @Operation(summary = "Vracanje vozila sa upisom kilometraze")
    public ReservationResponse returnVehicle(@PathParam("id") String id, ReturnVehicleRequest request) {

        return reservationService.returnVehicle(parseId(id), request);
    }

    private Long parseOptionalId(String value) {

        if (value == null) {
            return null;
        }

        return parseId(value);
    }

    private Long parseId(String value) {

        try {

            long id = Long.parseLong(value);

            if (id <= 0) {
                throw new BadRequestException("Neispravan ID.");
            }

            return id;

        } catch (NumberFormatException e) {
            throw new BadRequestException("Neispravan ID.");
        }
    }

    private int parseInteger(String value) {

        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new BadRequestException("Neispravan numericki parametar.");
        }
    }

    private ReservationStatus parseStatus(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {

            return ReservationStatus.valueOf(
                    value.trim().toUpperCase(Locale.ROOT)
            );

        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Neispravan status rezervacije.");
        }
    }
}