package tn.esprit.ateliers.events;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "skillforge.workshop.events-enabled", havingValue = "true")
class WorkshopCompletedPublisher {
    private static final Logger log = LoggerFactory.getLogger(WorkshopCompletedPublisher.class);

    private final WorkshopOutboxRepository entries;
    private final RabbitTemplate rabbit;
    private final String exchange;
    private final String routingKey;

    WorkshopCompletedPublisher(WorkshopOutboxRepository entries, RabbitTemplate rabbit,
            @Value("${skillforge.workshop.exchange:skillforge.events}") String exchange,
            @Value("${skillforge.workshop.routing-key:workshop.completed}") String routingKey) {
        this.entries = entries;
        this.rabbit = rabbit;
        this.exchange = exchange;
        this.routingKey = routingKey;
    }

    @Scheduled(fixedDelayString = "${skillforge.workshop.publish-delay-ms:2000}")
    @Transactional
    public void publishPending() {
        entries.findFirstByPublishedAtIsNullOrderByQueuedAtAscEventIdAsc().ifPresent(this::publish);
    }

    private void publish(WorkshopOutboxEntry entry) {
        var id = entry.eventId.toString();
        var message = MessageBuilder.withBody(entry.payload.getBytes(StandardCharsets.UTF_8))
                .setContentType("application/json")
                .setMessageId(id)
                .setType("WorkshopCompleted")
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .build();
        var correlation = new CorrelationData(id);
        try {
            rabbit.send(exchange, routingKey, message, correlation);
            var confirm = correlation.getFuture().get(5, TimeUnit.SECONDS);
            if (confirm.isAck() && correlation.getReturned() == null) {
                entry.publishedAt = Instant.now();
            } else {
                log.warn("WorkshopCompleted {} was not routed or confirmed; will retry", id);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("WorkshopCompleted {} publication interrupted; will retry", id);
        } catch (org.springframework.amqp.AmqpException | ExecutionException | TimeoutException ex) {
            log.warn("WorkshopCompleted {} publication failed; will retry: {}", id, ex.toString());
        }
    }
}
