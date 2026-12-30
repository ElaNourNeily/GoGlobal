package tn.esprit.ateliers.catalogue;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Component
@ConditionalOnProperty(name = "skillforge.catalogue.events-enabled", havingValue = "true")
class CataloguePublicationListener {
    private final EntityManager entities;
    private final ObjectMapper json;

    CataloguePublicationListener(EntityManager entities, ObjectMapper json) {
        this.entities = entities;
        this.json = json;
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "skillforge.ms3.formations.v1", durable = "true"),
            exchange = @Exchange(value = "skillforge.events", type = "topic"),
            key = "formation.published"))
    @Transactional
    public void recordPublication(Message message) {
        Publication event;
        try {
            event = json.readValue(message.getBody(), Publication.class);
        } catch (RuntimeException ex) {
            throw new AmqpRejectAndDontRequeueException("Invalid FormationPublished JSON", ex);
        }
        if (event == null || event.eventId() == null || event.formationId() == null || event.version() < 1) {
            throw new AmqpRejectAndDontRequeueException("Incomplete FormationPublished event");
        }
        if (entities.find(CataloguePublication.class, event.eventId()) == null) {
            entities.persist(new CataloguePublication(event.eventId(), event.formationId(), event.version()));
        }
    }

    record Publication(UUID eventId, UUID formationId, int version) {}
}
