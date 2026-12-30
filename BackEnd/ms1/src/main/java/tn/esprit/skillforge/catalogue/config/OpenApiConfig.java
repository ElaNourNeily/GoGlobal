package tn.esprit.skillforge.catalogue.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {


    @Bean
    OpenAPI catalogueOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("SkillForge — MS1 Catalogue pédagogique")
                        .version("v1")
                        .description("Formations, modules, ressources et prerequis."));
    }

    @Bean
    GroupedOpenApi publicApi() {
        return GroupedOpenApi.builder().group("1-api-publique").pathsToMatch("/api/v1/**").build();
    }

    @Bean
    GroupedOpenApi internalApi() {
        return GroupedOpenApi.builder().group("2-api-interne").pathsToMatch("/internal/v1/**").build();
    }
}
