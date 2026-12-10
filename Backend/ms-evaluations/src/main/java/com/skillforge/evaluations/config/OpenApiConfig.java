package com.skillforge.evaluations.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI evaluationsOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MS4 - Évaluations Pédagogiques API")
                        .description("Gestion des évaluations, questions et tentatives pour SkillForge")
                        .version("1.0.0"));
    }
}
