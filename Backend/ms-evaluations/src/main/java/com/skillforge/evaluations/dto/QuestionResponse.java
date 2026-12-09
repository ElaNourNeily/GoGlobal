package com.skillforge.evaluations.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;
import java.util.UUID;

/**
 * DTO de retour pour une question (QCM).
 * 
 * IMPORTANT : bonneReponse est EXCLU pour les étudiants (sécurité).
 * Les options sont retournées au format Map {"A": "texte", "B": "texte"}.
 */
@Schema(description = "Question retournée par l'API (sans la bonne réponse)")
public record QuestionResponse(

        @Schema(example = "123e4567-e89b-12d3-a456-426614174000")
        UUID id,

        @Schema(example = "123e4567-e89b-12d3-a456-426614174000")
        UUID evaluationId,

        @Schema(example = "Qu'est-ce que Java ?")
        String enonce,

        @Schema(example = "{\"A\": \"Un langage\", \"B\": \"Un café\", \"C\": \"Un framework\"}")
        Map<String, String> options,

        @Schema(example = "10.0")
        Double points,

        @Schema(example = "1")
        Integer ordre
) {
    // bonneReponse est volontairement EXCLU (ne doit pas être exposé aux étudiants)
}
