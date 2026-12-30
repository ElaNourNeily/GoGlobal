package com.skillforge.ms5.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "workshop_completions")
public class WorkshopCompletion {
    @Id
    @Column(name = "event_id")
    private UUID eventId;

    @Column(name = "atelier_id", nullable = false)
    private UUID atelierId;

    @Column(name = "formation_id", nullable = false)
    private UUID formationId;

    @Column(name = "completed_at", nullable = false)
    private LocalDateTime completedAt;

    @ElementCollection
    @CollectionTable(name = "workshop_completion_participants",
            joinColumns = @JoinColumn(name = "event_id"))
    @Column(name = "participant_id", nullable = false)
    private Set<UUID> participantIds = new HashSet<>();

    protected WorkshopCompletion() {}

    public WorkshopCompletion(UUID eventId, UUID atelierId, UUID formationId,
            LocalDateTime completedAt, Set<UUID> participantIds) {
        this.eventId = eventId;
        this.atelierId = atelierId;
        this.formationId = formationId;
        this.completedAt = completedAt;
        this.participantIds.addAll(participantIds);
    }
}
