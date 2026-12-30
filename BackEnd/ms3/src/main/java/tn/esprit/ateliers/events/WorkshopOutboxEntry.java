package tn.esprit.ateliers.events;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "workshop_outbox")
class WorkshopOutboxEntry {
    @Id
    UUID eventId;

    @Column(nullable = false)
    Instant queuedAt;

    @Lob
    @Column(nullable = false)
    String payload;

    Instant publishedAt;

    protected WorkshopOutboxEntry() {}

    WorkshopOutboxEntry(UUID eventId, String payload) {
        this.eventId = eventId;
        this.payload = payload;
        this.queuedAt = Instant.now();
    }
}
