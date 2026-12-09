package com.skillforge.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Bean
    public RouteLocator skillforgeRoutes(
            RouteLocatorBuilder builder) {

        return builder.routes()

                // MS2 - Competitions

                .route("ms2-competitions", r -> r

                        .path(
                                "/api/v1/competitions",
                                "/api/v1/competitions/**",
                                "/api/v1/defis",
                                "/api/v1/defis/**",
                                "/api/v1/participations",
                                "/api/v1/participations/**",
                                "/api/v1/integrations/evaluations/**"
                        )

                        .uri("lb://ms-competitions")
                )

                .build();
    }
}