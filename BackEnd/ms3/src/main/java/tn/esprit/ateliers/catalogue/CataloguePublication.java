package tn.esprit.ateliers.catalogue;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

@Entity
class CataloguePublication {
    @Id
    UUID eventId;
    UUID formationId;
    int version;

    protected CataloguePublication() {}

    CataloguePublication(UUID eventId, UUID formationId, int version) {
        this.eventId = eventId;
        this.formationId = formationId;
        this.version = version;
    }
}
