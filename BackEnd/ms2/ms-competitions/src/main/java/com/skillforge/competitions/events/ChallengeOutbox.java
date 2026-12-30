package com.skillforge.competitions.events;

import com.skillforge.competitions.entities.Participation;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Component
public class ChallengeOutbox {
    private final ChallengeOutboxRepository entries;
    private final ObjectMapper json;

    ChallengeOutbox(ChallengeOutboxRepository entries, ObjectMapper json) {
        this.entries = entries;
        this.json = json;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(Participation participation) {
        var challenge = participation.getDefi();
        var event = new ChallengeCompleted(UUID.randomUUID(), 1, challenge.getCompetition().getId(),
                challenge.getId(), participation.getId(), participation.getUserId(),
                participation.getScoreFinal(), Instant.now());
        entries.save(new ChallengeOutboxEntry(event.eventId(), json.writeValueAsString(event)));
    }
}
