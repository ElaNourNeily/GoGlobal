package com.skillforge.competitions.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.springdoc.core.customizers.OpenApiCustomizer;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerSecurityConfig {

    @Bean
    public OpenApiCustomizer swaggerJwtCustomizer() {

        return openApi -> {

            if (openApi.getComponents() == null) {

                openApi.setComponents(
                        new Components()
                );
            }

            openApi.getComponents()
                    .addSecuritySchemes(
                            "bearerAuth",

                            new SecurityScheme()
                                    .type(
                                            SecurityScheme.Type.HTTP
                                    )
                                    .scheme("bearer")
                                    .bearerFormat("JWT")
                    );

            openApi.addSecurityItem(
                    new SecurityRequirement()
                            .addList("bearerAuth")
            );
        };
    }
}