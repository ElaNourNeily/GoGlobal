package tn.esprit.ateliers.events;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

interface WorkshopOutboxRepository extends JpaRepository<WorkshopOutboxEntry, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<WorkshopOutboxEntry> findFirstByPublishedAtIsNullOrderByQueuedAtAscEventIdAsc();
}
