package com.skillforge.evaluations.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.Map;
import java.util.UUID;

@Schema(description = "Données pour soumettre les réponses d'une tentative")
public record TentativeRequest(

        @Schema(description = "ID de l'évaluation", example = "123e4567-e89b-12d3-a456-426614174000")
        @NotNull(message = "evaluationId is required")
        UUID evaluationId,

        @Schema(description = "ID de l'utilisateur", example = "123e4567-e89b-12d3-a456-426614174000")
        @NotNull(message = "userId is required")
        UUID userId,

        @Schema(description = "Réponses de l'étudiant : questionId -> réponse", 
                example = "{\"123e4567-e89b-12d3-a456-426614174000\": \"1\", \"223e4567-e89b-12d3-a456-426614174000\": \"true\"}")
        @NotNull(message = "reponses is required")
        Map<String, String> reponses
) {
}
