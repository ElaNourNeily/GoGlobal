package com.skillforge.competitions.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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
                                manches et classements. Edition autonome (developpement local).
                                """)
                        .contact(new Contact()
                                .name("SkillForge - ESPRIT")));
    }
}
