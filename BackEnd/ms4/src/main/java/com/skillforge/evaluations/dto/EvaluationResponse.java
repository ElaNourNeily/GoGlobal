package com.skillforge.evaluations.dto;

import com.skillforge.evaluations.entity.EvaluationStatut;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "Évaluation retournée par l'API")
public record EvaluationResponse(

        @Schema(example = "123e4567-e89b-12d3-a456-426614174000")
        UUID id,

        @Schema(example = "Examen Java Spring Boot")
        String titre,

        @Schema(example = "Évaluation sur les microservices Spring Boot")
        String description,

        @Schema(example = "123e4567-e89b-12d3-a456-426614174000")
        UUID formationRef,

        @Schema(example = "PUBLIEE")
        EvaluationStatut statut,

        @Schema(example = "60")
        Integer dureeMinutes,

        @Schema(example = "50.0")
        Double scoreMinimum,

        @Schema(example = "2026-01-15T10:30:00")
        LocalDateTime createdAt,

        @Schema(example = "2026-01-15T14:00:00")
        LocalDateTime updatedAt
) {
}
