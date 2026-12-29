package tn.esprit.skillforge.catalogue.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.skillforge.catalogue.domain.EtatFormation;

import java.util.UUID;

/**
 * Contrat INTERNE consommé par MS3 (Ateliers, via OpenFeign) et MS6 (Feedbacks, via client REST Python) :
 * {@code GET /internal/v1/formations/{id}/statut}.
 */
@Schema(description = "Statut d'une formation pour les autres microservices")
public record StatutFormationResponse(
        UUID id,
        String titre,
        EtatFormation statut,
        int version,
        @Schema(description = "true si statut = PUBLIEE : un atelier ou un feedback peut s'y rattacher") boolean publiee) {
}
