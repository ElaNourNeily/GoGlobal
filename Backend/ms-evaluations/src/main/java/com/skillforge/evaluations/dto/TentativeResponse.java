package com.skillforge.evaluations.dto;

import com.skillforge.evaluations.entity.TentativeStatut;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Schema(description = "Tentative retournée par l'API")
public record TentativeResponse(

        @Schema(example = "123e4567-e89b-12d3-a456-426614174000")
        UUID id,

        @Schema(example = "123e4567-e89b-12d3-a456-426614174000")
        UUID evaluationId,

        @Schema(example = "123e4567-e89b-12d3-a456-426614174000")
        UUID userId,

        @Schema(example = "{\"123e4567-e89b-12d3-a456-426614174000\": \"1\"}")
        Map<String, String> reponses,

        @Schema(example = "75.5")
        Double score,

        @Schema(example = "VALIDEE")
        TentativeStatut statut,

        @Schema(example = "2026-01-15T10:00:00")
        LocalDateTime dateDebut,

        @Schema(example = "2026-01-15T11:30:00")
        LocalDateTime dateFin
) {
}
