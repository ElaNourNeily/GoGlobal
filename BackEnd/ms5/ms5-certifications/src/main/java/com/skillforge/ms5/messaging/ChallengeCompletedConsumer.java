package com.skillforge.ms5.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillforge.ms5.domain.ChallengeCompletion;
import com.skillforge.ms5.domain.ProcessedEvent;
import com.skillforge.ms5.repository.ChallengeCompletionRepository;
import com.skillforge.ms5.repository.ProcessedEventRepository;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.messaging.challenge-consumer-enabled", havingValue = "true")
class ChallengeCompletedConsumer {
    private static final Logger log = LoggerFactory.getLogger(ChallengeCompletedConsumer.class);
    private final ObjectMapper json;
    private final ChallengeCompletionRepository challenges;
    private final ProcessedEventRepository processed;

    ChallengeCompletedConsumer(ObjectMapper json, ChallengeCompletionRepository challenges,
            ProcessedEventRepository processed) {
        this.json = json;
        this.challenges = challenges;
        this.processed = processed;
    }

    @RabbitListener(queues = "${app.messaging.challenge-queue}")
    @Transactional
    public void consume(Message message) {
        ChallengeEvent event;
        try {
            event = json.readValue(message.getBody(), ChallengeEvent.class);
        } catch (IOException ex) {
            throw new AmqpRejectAndDontRequeueException("Invalid ChallengeCompleted JSON", ex);
        }
        if (event == null || event.version() != 1 || event.eventId() == null || event.competitionId() < 1
                || event.challengeId() < 1 || event.participationId() < 1 || event.userId() == null
                || event.userId().isBlank() || event.scoreFinal() == null || event.scoreFinal().signum() < 0
                || event.completedAt() == null) {
            throw new AmqpRejectAndDontRequeueException("Invalid ChallengeCompleted v1 payload");
        }

        String id = event.eventId().toString();
        if (processed.existsById(id)) {
            return;
        }
        challenges.save(new ChallengeCompletion(event.eventId(), event.competitionId(), event.challengeId(),
                event.participationId(), event.userId(), event.scoreFinal(), event.completedAt()));
        processed.save(new ProcessedEvent(id, "ChallengeCompleted"));
        log.info("ChallengeCompleted recorded for participation {}", event.participationId());
    }

    private record ChallengeEvent(UUID eventId, int version, long competitionId, long challengeId,
            long participationId, String userId, BigDecimal scoreFinal, Instant completedAt) {}
}
