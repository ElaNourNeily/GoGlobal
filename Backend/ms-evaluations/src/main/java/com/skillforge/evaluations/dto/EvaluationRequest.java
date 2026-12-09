package com.skillforge.evaluations.dto;

import com.skillforge.evaluations.entity.EvaluationStatut;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.util.UUID;

@Schema(description = "Données pour créer ou modifier une évaluation")
public record EvaluationRequest(

        @Schema(description = "Titre de l'évaluation", example = "Examen Java Spring Boot")
        @NotBlank(message = "titre is required")
        @Size(max = 200, message = "titre must be at most 200 characters")
        String titre,

        @Schema(description = "Description de l'évaluation", example = "Évaluation sur les microservices Spring Boot")
        @Size(max = 2000, message = "description must be at most 2000 characters")
        String description,

        @Schema(description = "Référence UUID de la formation (MS1)", example = "123e4567-e89b-12d3-a456-426614174000")
        @NotNull(message = "formationRef is required")
        UUID formationRef,

        @Schema(description = "Statut de l'évaluation", example = "BROUILLON")
        @NotNull(message = "statut is required")
        EvaluationStatut statut,

        @Schema(description = "Durée en minutes", example = "60")
        @NotNull(message = "dureeMinutes is required")
        @Min(value = 1, message = "dureeMinutes must be at least 1")
        @Max(value = 300, message = "dureeMinutes must be at most 300")
        Integer dureeMinutes,

        @Schema(description = "Score minimum pour valider (0-100)", example = "50.0")
        @NotNull(message = "scoreMinimum is required")
        @DecimalMin(value = "0.0", message = "scoreMinimum must be at least 0")
        @DecimalMax(value = "100.0", message = "scoreMinimum must be at most 100")
        Double scoreMinimum
) {
}
