package com.skillforge.ms5.repository;

import com.skillforge.ms5.domain.WorkshopCompletion;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkshopCompletionRepository extends JpaRepository<WorkshopCompletion, UUID> {
 @org.springframework.data.jpa.repository.Query("select count(distinct w.atelierId) from WorkshopCompletion w join w.participantIds p where p = :user") long countForParticipant(@org.springframework.data.repository.query.Param("user") UUID user);
}
