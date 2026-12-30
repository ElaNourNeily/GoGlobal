package tn.esprit.ateliers.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI ateliersOpenApi() {
        return new OpenAPI().info(new Info()
                .title("SkillForge - MS3 Ateliers API")
                .version("v1")
                .description("Workshops and reservations. Create a workshop first, then use its id to book a reservation. "
                        + "Use future dates. The local profile skips the MS1 formation check for standalone testing."));
    }
}
