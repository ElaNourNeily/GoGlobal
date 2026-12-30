package com.skillforge.evaluations.dto;

import com.skillforge.evaluations.entity.EvaluationStatut;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO minimal pour vérifier le statut d'une évaluation (usage interne MS2).
 * Utilisé par MS2-Challenges pour vérifier qu'une évaluation existe et est publiée
 * avant de la lier à un challenge.
 */
public record EvaluationStatutDTO(
        UUID id,
        String titre,
        EvaluationStatut statut,
        UUID formationRef,
        Integer dureeMinutes,
        Double scoreMinimum,
        Integer nombreQuestions,
        LocalDateTime updatedAt
) {
}
