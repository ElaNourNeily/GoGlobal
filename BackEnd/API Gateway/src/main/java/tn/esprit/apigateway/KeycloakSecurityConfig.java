package tn.esprit.apigateway;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

@Configuration
class KeycloakSecurityConfig {
    private static final String[] CATALOGUE = {
        "/api/v1/formations/**", "/api/v1/modules/**", "/api/v1/ressources/**", "/api/v1/prerequis/**"
    };

    @Bean
    SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http,
            @Value("${KEYCLOAK_CLIENT_ID:API Gateway}") String clientId) {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> authorities(jwt, clientId));

        return http
            .csrf(ServerHttpSecurity.CsrfSpec::disable)
            .cors(Customizer.withDefaults())
            .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
            .authorizeExchange(exchanges -> exchanges
                .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .pathMatchers("/actuator/health", "/actuator/info").permitAll()
                .pathMatchers(HttpMethod.GET, "/api/v1/formations/*/impact").hasAnyRole("TEACHER", "ADMIN")
                .pathMatchers(HttpMethod.POST, CATALOGUE).hasAnyRole("TEACHER", "ADMIN")
                .pathMatchers(HttpMethod.PUT, CATALOGUE).hasAnyRole("TEACHER", "ADMIN")
                .pathMatchers(HttpMethod.PATCH, CATALOGUE).hasAnyRole("TEACHER", "ADMIN")
                .pathMatchers(HttpMethod.DELETE, CATALOGUE).hasAnyRole("TEACHER", "ADMIN")
                .pathMatchers("/api/v1/**").authenticated()
                .anyExchange().denyAll())
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt ->
                jwt.jwtAuthenticationConverter(new ReactiveJwtAuthenticationConverterAdapter(converter))))
            .build();
    }

    static Collection<GrantedAuthority> authorities(Jwt jwt, String clientId) {
        Set<GrantedAuthority> result = new HashSet<>(new JwtGrantedAuthoritiesConverter().convert(jwt));
        addRoles(result, jwt.getClaim("realm_access"));
        Object resources = jwt.getClaim("resource_access");
        if (resources instanceof Map<?, ?> map) {
            addRoles(result, map.get(clientId));
        }
        return result;
    }

    private static void addRoles(Set<GrantedAuthority> result, Object container) {
        if (container instanceof Map<?, ?> map && map.get("roles") instanceof Collection<?> roles) {
            for (Object role : roles) {
                if (role instanceof String name && !name.isBlank()) {
                    result.add(new SimpleGrantedAuthority("ROLE_" + name));
                }
            }
        }
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${FRONTEND_ORIGIN:http://localhost:4200}") String origin) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of(origin));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-User-Id"));
        cors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }

    // For loopback-only legacy services: never trust a caller-supplied identity.
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    GlobalFilter verifiedUserHeader() {
        return (exchange, chain) -> exchange.getPrincipal().map(java.security.Principal::getName)
            .defaultIfEmpty("")
            .flatMap(subject -> {
                var request = exchange.getRequest().mutate().headers(headers -> {
                    headers.remove("X-User-Id");
                    if (!subject.isBlank()) headers.set("X-User-Id", subject);
                }).build();
                return chain.filter(exchange.mutate().request(request).build());
            });
    }
}

