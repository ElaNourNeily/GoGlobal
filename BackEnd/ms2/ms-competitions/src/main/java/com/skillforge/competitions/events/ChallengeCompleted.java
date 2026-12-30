package com.skillforge.competitions.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ChallengeCompleted(UUID eventId, int version, long competitionId, long challengeId,
        long participationId, String userId, BigDecimal scoreFinal, Instant completedAt) {}
