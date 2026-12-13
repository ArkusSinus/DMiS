package projekat.config;

import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.jackson.JacksonFeature;

import projekat.rest.VehicleResource;
import projekat.exception.GlobalExceptionMapper;
import projekat.rest.OpenApiResource;

public class RestConfig extends ResourceConfig {

    public RestConfig() {

        register(VehicleResource.class);
        register(GlobalExceptionMapper.class);
        register(JacksonFeature.class);
        register(OpenApiResource.class);
    }
}