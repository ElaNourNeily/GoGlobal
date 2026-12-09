package com.skillforge.evaluations.config;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Convertisseur JWT → Authentication pour extraire les rôles Keycloak.
 * 
 * Structure JWT Keycloak :
 * {
 *   "sub": "uuid",   // userId
 *   "realm_access": {
 *     "roles": ["STUDENT", "TEACHER", ...]
 *   },
 *   "resource_access": {
 *     "ms-evaluations": {
 *       "roles": ["SERVICE"]
 *     }
 *   }
 * }
 * 
 * On mappe les rôles en ajoutant le préfixe ROLE_ (convention Spring Security).
 */
@Component
public class JwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = extractAuthorities(jwt);
        return new JwtAuthenticationToken(jwt, authorities);
    }

    /**
     * Extrait les rôles depuis realm_access.roles ET resource_access.ms-evaluations.roles
     */
    private Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        // Rôles du realm (ex: STUDENT, TEACHER, ORGANIZER, CERTIFIER)
        List<String> realmRoles = extractRealmRoles(jwt);
        
        // Rôles spécifiques au client ms-evaluations (ex: SERVICE pour endpoints internes)
        List<String> clientRoles = extractClientRoles(jwt, "ms-evaluations");
        
        // Fusionner les deux listes
        return realmRoles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .collect(Collectors.toList());
    }

    @SuppressWarnings("unchecked")
    private List<String> extractRealmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if (realmAccess != null && realmAccess.containsKey("roles")) {
            return (List<String>) realmAccess.get("roles");
        }
        return Collections.emptyList();
    }

    @SuppressWarnings("unchecked")
    private List<String> extractClientRoles(Jwt jwt, String clientId) {
        Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
        if (resourceAccess != null && resourceAccess.containsKey(clientId)) {
            Map<String, Object> client = (Map<String, Object>) resourceAccess.get(clientId);
            if (client.containsKey("roles")) {
                return (List<String>) client.get("roles");
            }
        }
        return Collections.emptyList();
    }
}
