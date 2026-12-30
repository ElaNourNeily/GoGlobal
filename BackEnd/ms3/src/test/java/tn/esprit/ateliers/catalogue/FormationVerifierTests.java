package tn.esprit.ateliers.catalogue;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import feign.FeignException;

class FormationVerifierTests {
    @Test
    void onlyPublishedFormationIsAccepted() {
        var client=mock(CatalogueClient.class); var verifier=new FormationVerifier(client,true);
        UUID id=UUID.randomUUID();
        when(client.statut(id)).thenReturn(new CatalogueClient.FormationStatus(id,"BROUILLON"));
        assertThatThrownBy(() -> verifier.verify(id)).isInstanceOf(ResponseStatusException.class);
        when(client.statut(id)).thenReturn(new CatalogueClient.FormationStatus(id,"PUBLIEE"));
        assertThatCode(() -> verifier.verify(id)).doesNotThrowAnyException();
    }
    @Test
    void catalogueOutageReturns503() {
        var client=mock(CatalogueClient.class); var error=mock(FeignException.class);
        UUID id=UUID.randomUUID(); when(error.status()).thenReturn(503); when(client.statut(id)).thenThrow(error);
        assertThatThrownBy(() -> new FormationVerifier(client,true).verify(id))
            .isInstanceOfSatisfying(ResponseStatusException.class,e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }
}
