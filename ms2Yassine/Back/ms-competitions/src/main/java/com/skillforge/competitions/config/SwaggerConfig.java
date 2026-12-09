package com.skillforge.competitions.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.servers.Server;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI skillForgeOpenAPI() {

        return new OpenAPI()

                .info(new Info()
                        .title("SkillForge - MS2")
                        .version("1.0.0")
                        .description("""
                                API REST de gestion des competitions
                                educatives, defis, participations,
                                manches et classements.
                                """)
                        .contact(new Contact()
                                .name("SkillForge - ESPRIT")))

                .servers(List.of(
                        new Server()
                                .url("http://localhost:8082")
                                .description("Serveur local MS2")
                ));
    }
}