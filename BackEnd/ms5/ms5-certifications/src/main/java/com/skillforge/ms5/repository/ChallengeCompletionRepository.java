package com.skillforge.ms5.repository;

import com.skillforge.ms5.domain.ChallengeCompletion;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChallengeCompletionRepository extends JpaRepository<ChallengeCompletion, UUID> {
 @org.springframework.data.jpa.repository.Query("select count(distinct c.participationId) from ChallengeCompletion c where c.userId = :user") long countDistinctParticipations(@org.springframework.data.repository.query.Param("user") String user);
}
