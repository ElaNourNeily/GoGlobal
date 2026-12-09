package com.skillforge.competitions.dto;

import java.math.BigDecimal;

public record ChallengeCompletedEvent(

        String eventId,

        String eventType,

        int schemaVersion,

        Long competitionId,

        Long defiId,

        Long participationId,

        String userId,

        BigDecimal score,

        BigDecimal penalite,

        BigDecimal scoreFinal,

        Integer pointsMax,

        String occurredAt

) {
}