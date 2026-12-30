package tn.esprit.apigateway;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import reactor.core.publisher.Mono;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"eureka.client.enabled=false", "spring.cloud.discovery.enabled=false"})
@Import(ApiGatewayApplicationTests.MockJwtConfig.class)
class ApiGatewayApplicationTests {
    @Value("${local.server.port}")
    private int port;

    // A test-only decoder isolates gateway authorization from the Keycloak server.
    @TestConfiguration
    static class MockJwtConfig {
        @Bean
        ReactiveJwtDecoder reactiveJwtDecoder() {
            return token -> {
                if (!List.of("student", "teacher").contains(token)) {
                    return Mono.error(new JwtException("Invalid test token"));
                }
                return Mono.just(Jwt.withTokenValue(token).header("alg", "RS256")
                        .subject("00000000-0000-0000-0000-000000000001")
                        .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60))
                        .claim("realm_access", Map.of("roles",
                                List.of(token.equals("teacher") ? "TEACHER" : "STUDENT")))
                        .build());
            };
        }
    }

    private HttpResponse<String> request(String method, String path, String token) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(15)).method(method, HttpRequest.BodyPublishers.noBody());
        if (token != null) request.header("Authorization", "Bearer " + token);
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void healthEndpointIsAvailable() throws Exception {
        assertThat(request("GET", "/actuator/health", null).statusCode()).isEqualTo(200);
    }

    @Test
    void apiRequiresJwt() throws Exception {
        assertThat(request("GET", "/api/v1/formations", null).statusCode()).isEqualTo(401);
    }

    @Test
    void authenticatedRoutesReturnServiceUnavailableWhenBackendsAreAbsent() throws Exception {
        for (String path : new String[]{"formations", "competitions", "ateliers",
                "evaluations", "certificats", "feedbacks"}) {
            assertThat(request("GET", "/api/v1/" + path, "student").statusCode()).as(path).isEqualTo(503);
        }
    }

    @Test
    void catalogueWriteRequiresTeacherOrAdmin() throws Exception {
        assertThat(request("POST", "/api/v1/formations", "student").statusCode()).isEqualTo(403);
        assertThat(request("POST", "/api/v1/formations", "teacher").statusCode()).isEqualTo(503);
    }

    @Test
    void internalApisAreNotRouted() throws Exception {
        assertThat(request("GET", "/internal/v1/formations/1/statut", "teacher").statusCode()).isEqualTo(403);
    }

    @Test
    void identityHeaderIsReplacedByJwtSubject() {
        var exchange = org.springframework.mock.web.server.MockServerWebExchange.from(
                org.springframework.mock.http.server.reactive.MockServerHttpRequest.get("/api/v1/portfolios")
                        .header("X-User-Id", "spoofed").build())
                .mutate().principal(Mono.just((java.security.Principal) () -> "verified-subject")).build();
        new KeycloakSecurityConfig().verifiedUserHeader().filter(exchange, forwarded -> {
            assertThat(forwarded.getRequest().getHeaders().get("X-User-Id"))
                    .containsExactly("verified-subject");
            return Mono.empty();
        }).block();
    }

    @Test
    void clientRolesAreReadFromKeycloakResourceAccess() {
        Jwt jwt = Jwt.withTokenValue("test").header("alg", "RS256").subject("user")
                .claim("resource_access", Map.of("API Gateway", Map.of("roles", List.of("TEACHER"))))
                .build();
        assertThat(KeycloakSecurityConfig.authorities(jwt, "API Gateway"))
                .extracting(org.springframework.security.core.GrantedAuthority::getAuthority)
                .contains("ROLE_TEACHER");
    }

    @Test
    void angularPreflightIsAccepted() throws Exception {
        var response = HttpClient.newHttpClient().send(HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + "/api/v1/formations"))
                .header("Origin", "http://localhost:4200")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "authorization,content-type")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody()).build(),
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Access-Control-Allow-Origin"))
                .contains("http://localhost:4200");
    }
}

