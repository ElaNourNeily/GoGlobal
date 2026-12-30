package com.skillforge.evaluations.messaging;

import com.skillforge.evaluations.config.RabbitMQConfig;
import com.skillforge.evaluations.event.AssessmentValidatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Listener de démonstration pour tester localement la publication RabbitMQ.
 * CE LISTENER N'EXISTE PAS EN PRODUCTION : il simule MS5/MS6 pour le développement.
 * 
 * Activation : ajouter dans application.properties
 * skillforge.demo-consumer=true
 * 
 * En production, MS5 et MS6 ont leurs propres listeners dans leurs microservices.
 */
@Component
@ConditionalOnProperty(name = "skillforge.demo-consumer", havingValue = "true")
public class DemoAssessmentListener {

    private static final Logger log = LoggerFactory.getLogger(DemoAssessmentListener.class);

    /**
     * Consomme les événements de la queue demo (pour test local uniquement).
     */
    @RabbitListener(queues = RabbitMQConfig.DEMO_QUEUE_NAME)
    public void handleAssessmentValidated(AssessmentValidatedEvent event) {
        log.info("📬 [DEMO] Received AssessmentValidated: eventId={}, tentativeId={}, userId={}, score={}/{}",
                event.eventId(), event.tentativeId(), event.userId(), event.score(), event.scoreMinimum());
        
        // Simulation traitement MS5 : mise à jour statut certification
        log.info("   → MS5 simulated: Update certification status for user {}", event.userId());
        
        // Simulation traitement MS6 : envoi notification
        log.info("   → MS6 simulated: Send congratulations email to user {}", event.userId());
    }
}
