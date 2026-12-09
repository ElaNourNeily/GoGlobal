package tn.esprit.skillforge.catalogue.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearer-jwt";

    @Bean
    OpenAPI catalogueOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("SkillForge — MS1 Catalogue pédagogique")
                        .version("v1")
                        .description("Formations, modules, ressources et prérequis. Les identifiants d'utilisateurs proviennent de Keycloak ; "
                                + "aucune authentification locale. Cliquez sur « Authorize » et collez un access token Keycloak."))
                .components(new Components().addSecuritySchemes(BEARER,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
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
