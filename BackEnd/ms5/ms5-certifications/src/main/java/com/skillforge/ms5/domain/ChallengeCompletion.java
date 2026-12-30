package com.skillforge.ms5.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "challenge_completions")
public class ChallengeCompletion {
    @Id
    @Column(name = "event_id")
    private UUID eventId;
    @Column(nullable = false)
    private long competitionId;
    @Column(nullable = false)
    private long challengeId;
    @Column(nullable = false)
    private long participationId;
    @Column(nullable = false)
    private String userId;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal scoreFinal;
    @Column(nullable = false)
    private Instant completedAt;

    protected ChallengeCompletion() {}

    public ChallengeCompletion(UUID eventId, long competitionId, long challengeId, long participationId,
            String userId, BigDecimal scoreFinal, Instant completedAt) {
        this.eventId = eventId;
        this.competitionId = competitionId;
        this.challengeId = challengeId;
        this.participationId = participationId;
        this.userId = userId;
        this.scoreFinal = scoreFinal;
        this.completedAt = completedAt;
    }
}
