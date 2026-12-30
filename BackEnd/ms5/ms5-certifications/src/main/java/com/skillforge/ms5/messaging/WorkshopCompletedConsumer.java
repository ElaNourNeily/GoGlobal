package com.skillforge.ms5.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillforge.ms5.domain.ProcessedEvent;
import com.skillforge.ms5.domain.WorkshopCompletion;
import com.skillforge.ms5.repository.ProcessedEventRepository;
import com.skillforge.ms5.repository.WorkshopCompletionRepository;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.messaging.workshop-consumer-enabled", havingValue = "true")
class WorkshopCompletedConsumer {
    private static final Logger log = LoggerFactory.getLogger(WorkshopCompletedConsumer.class);
    private final ObjectMapper json;
    private final WorkshopCompletionRepository workshops;
    private final ProcessedEventRepository processed;

    WorkshopCompletedConsumer(ObjectMapper json, WorkshopCompletionRepository workshops,
            ProcessedEventRepository processed) {
        this.json = json;
        this.workshops = workshops;
        this.processed = processed;
    }

    @RabbitListener(queues = "${app.messaging.workshop-queue}")
    @Transactional
    public void consume(Message message) {
        WorkshopEvent event;
        try {
            event = json.readValue(message.getBody(), WorkshopEvent.class);
        } catch (IOException ex) {
            throw new AmqpRejectAndDontRequeueException("Invalid WorkshopCompleted JSON", ex);
        }
        if (event == null || event.version() != 1 || event.eventId() == null || event.atelierId() == null
                || event.formationId() == null || event.completedAt() == null || event.participantIds() == null
                || event.participantIds().stream().anyMatch(Objects::isNull)) {
            throw new AmqpRejectAndDontRequeueException("Invalid WorkshopCompleted v1 payload");
        }

        String id = event.eventId().toString();
        if (processed.existsById(id)) {
            return;
        }

        workshops.save(new WorkshopCompletion(event.eventId(), event.atelierId(), event.formationId(),
                event.completedAt(), Set.copyOf(event.participantIds())));
        processed.save(new ProcessedEvent(id, "WorkshopCompleted"));
        log.info("WorkshopCompleted recorded for workshop {}", event.atelierId());
    }

    private record WorkshopEvent(UUID eventId, int version, UUID atelierId, UUID formationId,
            LocalDateTime completedAt, List<UUID> participantIds) {}
}
