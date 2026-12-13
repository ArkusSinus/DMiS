package projekat.config;

import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.jackson.JacksonFeature;

import projekat.rest.VehicleResource;
import projekat.rest.ReservationResource;
import projekat.rest.OpenApiResource;
import projekat.exception.GlobalExceptionMapper;
import projekat.rest.VehicleServiceResource;

public class RestConfig extends ResourceConfig {

    public RestConfig() {

        register(VehicleResource.class);
        register(ReservationResource.class);
        register(OpenApiResource.class);

        register(GlobalExceptionMapper.class);
        register(JacksonFeature.class);
        register(JacksonConfig.class);

        register(VehicleServiceResource.class);
    }
}