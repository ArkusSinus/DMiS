package projekat.voznipark2.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI vozniParkOpenAPI() {

        return new OpenAPI()
                .info(new Info()
                        .title("Vozni park - Deo B")
                        .description(
                                "Slojevita SOA aplikacija"
                        )
                        .version("1.0"));
    }
}