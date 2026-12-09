package com.skillforge.evaluations.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuration Spring Security pour MS4-Évaluations (OAuth2 Resource Server).
 * 
 * Architecture Keycloak :
 * - Realm : skillforge (port 8180)
 * - Rôles : STUDENT, TEACHER, ORGANIZER, WORKSHOP_MANAGER, CERTIFIER
 * - Clients :
 *   - gateway (confidential, service accounts) : routes publiques via port 8087
 *   - ms-evaluations (direct access) : endpoints internes entre microservices
 * 
 * Règles d'autorisation :
 * - GET /api/v1/evaluations/** → TEACHER ou STUDENT (lecture)
 * - POST/PATCH/DELETE /api/v1/evaluations/** → TEACHER uniquement (écriture)
 * - POST /api/v1/evaluations/{id}/generer → STUDENT (générer questionnaire)
 * - POST /api/v1/tentatives/{id}/corriger → STUDENT (corriger sa propre tentative)
 * - GET /internal/v1/** → SERVICE (client credentials, appels inter-microservices)
 * - /actuator/**, /swagger-ui/**, /v3/api-docs/** → Public (monitoring et doc)
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationConverter jwtAuthenticationConverter;

    public SecurityConfig(JwtAuthenticationConverter jwtAuthenticationConverter) {
        this.jwtAuthenticationConverter = jwtAuthenticationConverter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Désactiver CSRF (API REST stateless)
                .csrf(csrf -> csrf.disable())
                
                // Session stateless (JWT uniquement)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                
                // Configuration OAuth2 Resource Server (Keycloak JWT)
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                )
                
                // Règles d'autorisation
                .authorizeHttpRequests(auth -> auth
                        // Endpoints publics (documentation et monitoring)
                        .requestMatchers("/actuator/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        
                        // TEST ONLY: Désactiver temporairement la sécurité pour les tests Swagger
                        // TODO: Supprimer cette ligne en production
                        .requestMatchers("/api/v1/**").permitAll()
                        
                        // Endpoints internes (communication inter-microservices)
                        // Note : En production, ces endpoints ne doivent PAS être exposés via la Gateway
                        .requestMatchers("/internal/v1/**").hasRole("SERVICE")
                        
                        // TEST ONLY: Allow everything else for testing
                        .anyRequest().permitAll()
                );

        return http.build();
    }
}
