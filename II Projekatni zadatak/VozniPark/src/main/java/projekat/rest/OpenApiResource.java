package projekat.rest;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import io.swagger.v3.core.util.Json;
import io.swagger.v3.jaxrs2.Reader;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;

import java.util.Set;
import java.util.List;

@Path("/openapi.json")
public class OpenApiResource {

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public String getOpenApi() throws Exception {

        OpenAPI openAPI = new OpenAPI()
                .info(new Info()
                        .title("Vozni park - 357")
                        .version("1.0")
                        .description("REST API za upravljanje voznim parkom"))
                .servers(List.of(
                        new Server().url("/api")
                ));

        Reader reader = new Reader(openAPI);

        OpenAPI result = reader.read(
                Set.of(
                        VehicleResource.class,
                        ReservationResource.class,
                        VehicleServiceResource.class
                )
        );

        return Json.mapper()
                .writerWithDefaultPrettyPrinter()
                .writeValueAsString(result);
    }
}