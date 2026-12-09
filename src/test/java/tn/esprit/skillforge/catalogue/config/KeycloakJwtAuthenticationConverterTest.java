package tn.esprit.skillforge.catalogue.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.authentication.AbstractAuthenticationToken;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakJwtAuthenticationConverterTest {

    private final KeycloakJwtAuthenticationConverter converter = new KeycloakJwtAuthenticationConverter("apiGateway");

    private Jwt jwt(Map<String, Object> claims) {
        Jwt.Builder b = Jwt.withTokenValue("t").header("alg", "none")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).subject("sub-1");
        claims.forEach(b::claim);
        return b.build();
    }

    @Test
    void lesRolesDuClientEtDuRealmDeviennentDesAutorites() {
        Jwt jwt = jwt(Map.of(
                "preferred_username", "ahmed",
                "resource_access", Map.of("apiGateway", Map.of("roles", List.of("teacher", "STUDENT")),
                        "autreClient", Map.of("roles", List.of("ignoré"))),
                "realm_access", Map.of("roles", List.of("admin"))));

        AbstractAuthenticationToken auth = converter.convert(jwt);

        assertThat(auth.getName()).isEqualTo("ahmed");
        assertThat(auth.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_TEACHER", "ROLE_STUDENT", "ROLE_ADMIN");
    }

    @Test
    void jetonSansRoleDonneAucuneAutoriteEtLeSubjectCommeNom() {
        AbstractAuthenticationToken auth = converter.convert(jwt(Map.of()));
        assertThat(auth.getAuthorities()).isEmpty();
        assertThat(auth.getName()).isEqualTo("sub-1");
    }
}
