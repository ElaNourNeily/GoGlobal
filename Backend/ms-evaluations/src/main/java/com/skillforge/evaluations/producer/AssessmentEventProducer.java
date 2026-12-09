package com.skillforge.evaluations.producer;

import com.skillforge.evaluations.config.RabbitMQConfig;
import com.skillforge.evaluations.event.AssessmentValidatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Producer RabbitMQ pour publier les événements liés aux évaluations.
 * MS4 publie uniquement AssessmentValidated (aucune consommation).
 * 
 * Gestion des erreurs :
 * - Si RabbitMQ est DOWN : log error, ne bloque PAS la réponse REST (fire-and-forget).
 * - Les consommateurs (MS5, MS6) doivent gérer l'idempotence via eventId.
 */
@Component
public class AssessmentEventProducer {

    private static final Logger log = LoggerFactory.getLogger(AssessmentEventProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public AssessmentEventProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * Publie un événement AssessmentValidated vers RabbitMQ.
     * Routing key : assessment.validated
     * Exchange : skillforge.events
     * 
     * @param event L'événement immutable à publier
     */
    public void publishAssessmentValidated(AssessmentValidatedEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE_NAME,
                    RabbitMQConfig.ROUTING_KEY_ASSESSMENT_VALIDATED,
                    event
            );
            
            log.info("✅ AssessmentValidated published: tentativeId={}, userId={}, score={}/{}",
                    event.tentativeId(), event.userId(), event.score(), event.scoreMinimum());
            
        } catch (Exception e) {
            // Ne pas propager l'exception : l'API REST doit répondre même si RabbitMQ est DOWN
            log.error("❌ Failed to publish AssessmentValidated event: tentativeId={}, error={}",
                    event.tentativeId(), e.getMessage(), e);
        }
    }
}
