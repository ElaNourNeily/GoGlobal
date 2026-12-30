package com.skillforge.evaluations.event;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Événement publié vers RabbitMQ quand une tentative d'évaluation est validée.
 * Consommé par MS5-Certifications (mise à jour automatique du statut de certification)
 * et MS6-Notifications (envoi d'email de félicitations).
 * 
 * Format : record Java immutable (depuis Java 14+).
 * Sérialisé en JSON par Jackson2JsonMessageConverter.
 */
public record AssessmentValidatedEvent(
        UUID eventId,           // Identifiant unique de l'événement (idempotence)
        UUID tentativeId,       // ID de la tentative validée
        UUID evaluationId,      // ID de l'évaluation associée
        UUID userId,            // ID de l'étudiant (Keycloak sub)
        UUID formationRef,      // Référence externe vers MS1-Catalogue
        Double score,           // Score obtenu (pourcentage 0-100)
        Double scoreMinimum,    // Score minimum requis pour validation
        LocalDateTime occurredAt // Timestamp de l'événement
) {
    /**
     * Factory method pour créer l'événement depuis les entités métier.
     */
    public static AssessmentValidatedEvent from(UUID tentativeId, UUID evaluationId, 
                                                 UUID userId, UUID formationRef,
                                                 Double score, Double scoreMinimum) {
        return new AssessmentValidatedEvent(
                UUID.randomUUID(),
                tentativeId,
                evaluationId,
                userId,
                formationRef,
                score,
                scoreMinimum,
                LocalDateTime.now()
        );
    }
}
