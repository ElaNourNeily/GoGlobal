package tn.esprit.ateliers.catalogue;

import feign.FeignException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;

@Component
public class FormationVerifier {
    private final CatalogueClient catalogue;
    private final boolean enabled;
    public FormationVerifier(CatalogueClient catalogue,
            @Value("${skillforge.catalogue.verification-enabled:true}") boolean enabled) {
        this.catalogue = catalogue;
        this.enabled = enabled;
    }
    public void verify(UUID id) {
        if (!enabled) return;
        CatalogueClient.FormationStatus result;
        try {
            result = catalogue.statut(id);
        } catch (FeignException e) {
            if (e.status() == 404) throw new ResponseStatusException(HttpStatus.CONFLICT, "Formation inexistante");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Catalogue indisponible");
        }
        // Proposed contract to align with MS1: {id, statut: PUBLIEE}.
        if (result == null || !id.equals(result.id()) || !"PUBLIEE".equals(result.statut())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La formation doit etre publiee");
        }
    }
}
