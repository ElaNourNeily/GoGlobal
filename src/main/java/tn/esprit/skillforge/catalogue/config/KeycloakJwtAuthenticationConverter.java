package tn.esprit.skillforge.catalogue.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Transforme les rôles Keycloak du JWT en autorités Spring Security (ROLE_TEACHER, ROLE_STUDENT...).
 * <p>
 * Spring ne lit pas {@code resource_access} tout seul (cf. cours Keycloak) : on lit
 * {@code resource_access.<client>.roles} (rôles du client, ex. « apiGateway ») et {@code realm_access.roles}.
 * Les rôles sont normalisés en MAJUSCULES : « teacher » et « TEACHER » donnent ROLE_TEACHER.
 */
@Component
public class KeycloakJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final String clientId;

    public KeycloakJwtAuthenticationConverter(@Value("${skillforge.security.client-id:apiGateway}") String clientId) {
        this.clientId = clientId;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();
        addRoles(authorities, jwt.getClaimAsMap("realm_access"));

        Map<String, Object> resourceAccess = jwt.getClaimAsMap("resource_access");
        if (resourceAccess != null && resourceAccess.get(clientId) instanceof Map<?, ?> client) {
            addRoles(authorities, client);
        }

        String principal = jwt.getClaimAsString("preferred_username");
        if (principal == null || principal.isBlank()) {
            principal = jwt.getSubject();
        }
        return new JwtAuthenticationToken(jwt, authorities, principal);
    }

    private static void addRoles(Set<GrantedAuthority> authorities, Map<?, ?> container) {
        if (container == null) {
            return;
        }
        Object roles = container.get("roles");
        if (roles instanceof Collection<?> list) {
            for (Object role : list) {
                if (role != null && !role.toString().isBlank()) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + role.toString().trim().toUpperCase(Locale.ROOT)));
                }
            }
        }
    }
}
