package tn.esprit.ateliers.events;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Component
public class WorkshopOutbox {
    private final WorkshopOutboxRepository entries;
    private final ObjectMapper json;

    WorkshopOutbox(WorkshopOutboxRepository entries, ObjectMapper json) {
        this.entries = entries;
        this.json = json;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(UUID atelierId, UUID formationId, LocalDateTime completedAt, Set<UUID> participants) {
        var event = new WorkshopCompleted(UUID.randomUUID(), 1, atelierId, formationId,
                completedAt, participants.stream().sorted().toList());
        entries.save(new WorkshopOutboxEntry(event.eventId(), json.writeValueAsString(event)));
    }
}
