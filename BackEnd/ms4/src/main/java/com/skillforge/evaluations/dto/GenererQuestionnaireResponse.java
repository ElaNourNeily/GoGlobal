package com.skillforge.evaluations.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

@Schema(description = "Questionnaire généré pour un étudiant (sans bonnes réponses)")
public record GenererQuestionnaireResponse(

        @Schema(example = "123e4567-e89b-12d3-a456-426614174000")
        UUID tentativeId,

        @Schema(example = "123e4567-e89b-12d3-a456-426614174000")
        UUID evaluationId,

        @Schema(description = "Liste des questions sans les bonnes réponses")
        List<QuestionResponse> questions
) {
}
