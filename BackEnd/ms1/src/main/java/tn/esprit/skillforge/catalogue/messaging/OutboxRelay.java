package tn.esprit.skillforge.catalogue.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.esprit.skillforge.catalogue.domain.OutboxEvent;
import tn.esprit.skillforge.catalogue.service.OutboxService;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Relaie les événements de l'outbox vers RabbitMQ (exchange {@code skillforge.events}).
 * <ul>
 *   <li>Message persistant, confirmé par le broker (publisher confirms) avant d'être marqué « publié »</li>
 *   <li>Broker arrêté : l'événement reste en base et sera retenté ; le catalogue continue de fonctionner (mode dégradé)</li>
 *   <li>Livraison « au moins une fois » : les consommateurs doivent être idempotents grâce à l'{@code eventId}</li>
 * </ul>
 */
@Component
@ConditionalOnProperty(name = "skillforge.outbox.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxService outbox;
    private final RabbitTemplate rabbit;
    private final String exchange;
    private final int batchSize;

    public OutboxRelay(OutboxService outbox, RabbitTemplate rabbit,
                       @Value("${skillforge.events.exchange:skillforge.events}") String exchange,
                       @Value("${skillforge.outbox.batch-size:50}") int batchSize) {
        this.outbox = outbox;
        this.rabbit = rabbit;
        this.exchange = exchange;
        this.batchSize = batchSize;
    }

    @Scheduled(fixedDelayString = "${skillforge.outbox.delay-ms:3000}",
            initialDelayString = "${skillforge.outbox.initial-delay-ms:5000}")
    public void relayer() {
        dispatchPending();
    }

    /** @return nombre d'événements effectivement publiés pendant ce passage */
    public synchronized int dispatchPending() {
        List<OutboxEvent> pending = outbox.enAttente(batchSize);
        int sent = 0;
        for (OutboxEvent event : pending) {
            try {
                publish(event);
                outbox.marquerPublie(event.getId());
                sent++;
                log.info("Événement {} ({}) publié sur {} avec la clé {}", event.getEventType(), event.getId(), exchange, event.getRoutingKey());
            } catch (RuntimeException e) {
                outbox.marquerEchec(event.getId(), e.getMessage());
                log.warn("RabbitMQ indisponible, {} événement(s) restent en attente ({})", pending.size() - sent, e.getMessage());
                break; // inutile d'insister : on réessaiera au prochain passage, dans l'ordre
            }
        }
        return sent;
    }

    private void publish(OutboxEvent event) {
        MessageProperties props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setContentEncoding(StandardCharsets.UTF_8.name());
        props.setMessageId(event.getId().toString());
        props.setType(event.getEventType());
        props.setHeader("eventType", event.getEventType());
        props.setHeader("eventVersion", FormationPublishedEvent.EVENT_VERSION);
        props.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        Message message = new Message(event.getPayload().getBytes(StandardCharsets.UTF_8), props);

        rabbit.invoke(operations -> {
            operations.send(exchange, event.getRoutingKey(), message);
            operations.waitForConfirmsOrDie(5_000);
            return null;
        });
    }
}
