package tn.esprit.skillforge.catalogue.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

@Schema(description = "« formationId exige requisId ». Refusé (409) si l'arc crée un cycle dans le graphe.")
public record PrerequisCreateRequest(
        @NotNull UUID formationId,
        @NotNull UUID requisId,
        @Schema(description = "true par défaut ; false = prérequis simplement recommandé") Boolean obligatoire) {
}
