package com.skillforge.competitions.events;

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
@ConditionalOnProperty(name = "skillforge.challenge.events-enabled", havingValue = "true")
class ChallengeCompletedPublisher {
    private static final Logger log = LoggerFactory.getLogger(ChallengeCompletedPublisher.class);

    private final ChallengeOutboxRepository entries;
    private final RabbitTemplate rabbit;
    private final String exchange;
    private final String routingKey;

    ChallengeCompletedPublisher(ChallengeOutboxRepository entries, RabbitTemplate rabbit,
            @Value("${skillforge.challenge.exchange:skillforge.events}") String exchange,
            @Value("${skillforge.challenge.routing-key:challenge.completed}") String routingKey) {
        this.entries = entries;
        this.rabbit = rabbit;
        this.exchange = exchange;
        this.routingKey = routingKey;
    }

    @Scheduled(fixedDelayString = "${skillforge.challenge.publish-delay-ms:2000}")
    @Transactional
    public void publishPending() {
        entries.findFirstByPublishedAtIsNullOrderByQueuedAtAscEventIdAsc().ifPresent(this::publish);
    }

    private void publish(ChallengeOutboxEntry entry) {
        var id = entry.eventId.toString();
        var message = MessageBuilder.withBody(entry.payload.getBytes(StandardCharsets.UTF_8))
                .setContentType("application/json")
                .setMessageId(id)
                .setType("ChallengeCompleted")
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .build();
        var correlation = new CorrelationData(id);
        try {
            rabbit.send(exchange, routingKey, message, correlation);
            var confirm = correlation.getFuture().get(5, TimeUnit.SECONDS);
            if (confirm.isAck() && correlation.getReturned() == null) {
                entry.publishedAt = Instant.now();
            } else {
                log.warn("ChallengeCompleted {} was not routed or confirmed; will retry", id);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("ChallengeCompleted {} publication interrupted; will retry", id);
        } catch (org.springframework.amqp.AmqpException | ExecutionException | TimeoutException ex) {
            log.warn("ChallengeCompleted {} publication failed; will retry: {}", id, ex.toString());
        }
    }
}
