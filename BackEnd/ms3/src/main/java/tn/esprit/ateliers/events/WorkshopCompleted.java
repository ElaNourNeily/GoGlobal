package tn.esprit.ateliers.events;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record WorkshopCompleted(UUID eventId, int version, UUID atelierId, UUID formationId,
        LocalDateTime completedAt, List<UUID> participantIds) {}
