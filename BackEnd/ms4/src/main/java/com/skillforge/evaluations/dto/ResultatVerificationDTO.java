package com.skillforge.evaluations.dto;

import com.skillforge.evaluations.entity.TentativeStatut;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO pour vérifier l'éligibilité d'un résultat de tentative (usage interne MS5).
 * Utilisé par MS5-Certifications pour vérifier qu'une tentative est validée
 * avant d'accorder une certification manuelle.
 */
public record ResultatVerificationDTO(
        UUID tentativeId,
        UUID evaluationId,
        String titreEvaluation,
        UUID userId,
        UUID formationRef,
        Double score,
        Double scoreMinimum,
        TentativeStatut statut,
        LocalDateTime dateFin,
        boolean eligible
) {
    /**
     * eligible = true si statut == VALIDEE et score >= scoreMinimum
     */
}
