package com.skillforge.competitions.events;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

interface ChallengeOutboxRepository extends JpaRepository<ChallengeOutboxEntry, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ChallengeOutboxEntry> findFirstByPublishedAtIsNullOrderByQueuedAtAscEventIdAsc();
}
