package com.skillforge.evaluations.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * DTO pour créer ou modifier une question (QCM - Questionnaire à Choix Multiples).
 * 
 * SIMPLIFICATION :
 * - Plus de TypeQuestion enum (seulement QCM)
 * - options : Map {"A": "texte", "B": "texte", ...}
 * - bonneReponse : "A", "B", "C"... OU texte libre (max 500 caractères)
 */
@Schema(description = "Données pour créer ou modifier une question")
public record QuestionRequest(

        @Schema(description = "ID de l'évaluation", example = "123e4567-e89b-12d3-a456-426614174000")
        @NotNull(message = "evaluationId is required")
        UUID evaluationId,

        @Schema(description = "Énoncé de la question", example = "Qu'est-ce que Java ?")
        @NotBlank(message = "enonce is required")
        @Size(max = 2000, message = "enonce must be less than 2000 characters")
        String enonce,

        @Schema(description = "Options de la question au format Map", 
                example = "{\"A\": \"Un langage de programmation\", \"B\": \"Un café\", \"C\": \"Un framework\"}")
        @NotNull(message = "options is required")
        @Size(min = 2, message = "options must have at least 2 choices")
        Map<String, String> options,

        @Schema(description = "Bonne réponse : clé de l'option (A, B, C...) OU texte libre", 
                example = "A")
        @NotBlank(message = "bonneReponse is required")
        @Size(max = 500, message = "bonneReponse must be less than 500 characters")
        String bonneReponse,

        @Schema(description = "Points attribués à cette question", example = "10.0")
        @NotNull(message = "points is required")
        @DecimalMin(value = "0.1", message = "points must be at least 0.1")
        Double points,

        @Schema(description = "Ordre d'affichage dans le questionnaire", example = "1")
        @NotNull(message = "ordre is required")
        @Min(value = 1, message = "ordre must be at least 1")
        Integer ordre
) {
}
