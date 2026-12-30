package com.skillforge.evaluations.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Producteur RabbitMQ pour les événements AssessmentValidated.
 * TODO : Activer après configuration RabbitMQ et Keycloak.
 * 
 * L'événement AssessmentValidated doit être publié vers MS5 (Certifications) 
 * et MS6 (Recommandations) lorsqu'une tentative est VALIDEE.
 */
@Component
public class AssessmentProducer {

    private static final Logger logger = LoggerFactory.getLogger(AssessmentProducer.class);

    // private final RabbitTemplate rabbitTemplate;
    // public static final String ASSESSMENT_EXCHANGE = "assessmentExchange";

    // public AssessmentProducer(RabbitTemplate rabbitTemplate) {
    //     this.rabbitTemplate = rabbitTemplate;
    // }

    /**
     * Publie un événement AssessmentValidated.
     * @param userId ID de l'étudiant
     * @param evaluationId ID de l'évaluation
     * @param score Score obtenu
     */
    public void publishAssessmentValidated(String userId, String evaluationId, double score) {
        logger.info("TODO: Publish AssessmentValidated event - userId: {}, evaluationId: {}, score: {}", 
                    userId, evaluationId, score);
        // String message = String.format("{\"userId\":\"%s\",\"evaluationId\":\"%s\",\"score\":%.2f}", 
        //                                userId, evaluationId, score);
        // rabbitTemplate.convertAndSend(ASSESSMENT_EXCHANGE, "", message);
        // logger.info("Published AssessmentValidated to {}: {}", ASSESSMENT_EXCHANGE, message);
    }
}
