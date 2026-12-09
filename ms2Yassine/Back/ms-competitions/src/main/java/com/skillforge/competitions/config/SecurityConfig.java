package com.skillforge.competitions.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import org.springframework.security.web.SecurityFilterChain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http

                .csrf(csrf -> csrf.disable())

                .httpBasic(basic -> basic.disable())

                .formLogin(form -> form.disable())

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        // Swagger et Actuator

                        .requestMatchers(
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs",
                                "/v3/api-docs/**",
                                "/actuator/health",
                                "/actuator/info"
                        ).permitAll()

                        // Consultation

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/competitions",
                                "/api/v1/competitions/{id}",
                                "/api/v1/competitions/{id}/classement",
                                "/api/v1/defis",
                                "/api/v1/defis/{id}"
                        ).hasAnyRole(
                                "ADMIN",
                                "ORGANISATEUR",
                                "ETUDIANT"
                        )

                        // Gestion et administration

                        .requestMatchers("/api/v1/**")
                        .hasAnyRole(
                                "ADMIN",
                                "ORGANISATEUR"
                        )

                        .anyRequest().denyAll()
                )

                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(
                                        jwtAuthenticationConverter()
                                )
                        )
                );

        return http.build();
    }

    @Bean
    public JwtAuthenticationConverter
    jwtAuthenticationConverter() {

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            Collection<GrantedAuthority> authorities =
                    new ArrayList<>();

            Map<String, Object> realmAccess =
                    jwt.getClaimAsMap("realm_access");

            if (realmAccess != null &&
                    realmAccess.get("roles")
                            instanceof Collection<?> roles) {

                for (Object role : roles) {

                    if (role instanceof String roleName) {

                        authorities.add(
                                new SimpleGrantedAuthority(
                                        "ROLE_" + roleName
                                )
                        );
                    }
                }
            }

            return authorities;
        });

        return converter;
    }
}