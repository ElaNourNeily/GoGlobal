package tn.esprit.ateliers.catalogue;

import feign.RequestInterceptor;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

// Loaded only in the Catalogue Feign context.
class CatalogueFeignConfiguration {
    @Bean
    @Profile("integration")
    RequestInterceptor catalogueAuthorization(
            @Value("${skillforge.catalogue.token-uri}") String tokenUri,
            @Value("${skillforge.catalogue.client-id}") String clientId,
            @Value("${skillforge.catalogue.client-secret}") String secret) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        var client = RestClient.builder().requestFactory(factory).build();
        return request -> {
            var form = new LinkedMultiValueMap<String, String>();
            form.add("grant_type", "client_credentials");
            try {
                var token = client.post().uri(tokenUri)
                        .headers(headers -> headers.setBasicAuth(clientId, secret))
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .body(form).retrieve().body(TokenResponse.class);
                if (token == null || token.access_token() == null || token.access_token().isBlank()) {
                    throw new IllegalStateException("Keycloak returned no access token");
                }
                request.header("Authorization", "Bearer " + token.access_token());
            } catch (org.springframework.web.client.RestClientException ex) {
                throw new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "Catalogue authentication unavailable");
            }
        };
    }

    record TokenResponse(String access_token) {}
}
