package tn.esprit.ateliers.catalogue;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@FeignClient(name = "ms-catalogue", url = "${skillforge.catalogue.url:}", configuration = CatalogueFeignConfiguration.class)
public interface CatalogueClient {
    @GetMapping("/internal/v1/formations/{id}/statut")
    FormationStatus statut(@PathVariable("id") UUID id);
    record FormationStatus(UUID id, String statut) {}
}
