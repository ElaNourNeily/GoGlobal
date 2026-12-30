package com.skillforge.competitions.events;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "challenge_outbox")
class ChallengeOutboxEntry {
    @Id
    UUID eventId;

    @Column(nullable = false)
    Instant queuedAt;

    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    String payload;

    Instant publishedAt;

    protected ChallengeOutboxEntry() {}

    ChallengeOutboxEntry(UUID eventId, String payload) {
        this.eventId = eventId;
        this.payload = payload;
        this.queuedAt = Instant.now();
    }
}

