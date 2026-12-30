package tn.esprit.skillforge.catalogue.dto;

import tn.esprit.skillforge.catalogue.domain.Ressource;
import tn.esprit.skillforge.catalogue.domain.TypeRessource;

import java.time.Instant;
import java.util.UUID;

public record RessourceResponse(
        UUID id,
        UUID moduleId,
        TypeRessource type,
        String titre,
        String url,
        Integer dureeMinutes,
        Instant createdAt,
        Instant updatedAt) {

    public static RessourceResponse from(Ressource r) {
        return new RessourceResponse(r.getId(), r.getModule().getId(), r.getType(), r.getTitre(), r.getUrl(),
                r.getDureeMinutes(), r.getCreatedAt(), r.getUpdatedAt());
    }
}
