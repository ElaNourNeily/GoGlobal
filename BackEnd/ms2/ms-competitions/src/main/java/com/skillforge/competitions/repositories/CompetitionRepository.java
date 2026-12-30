package com.skillforge.competitions.repositories;

import com.skillforge.competitions.entities.Competition;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CompetitionRepository
        extends JpaRepository<Competition, Long>,
        JpaSpecificationExecutor<Competition> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Competition c WHERE c.id = :id")
    Optional<Competition> findLockedById(@Param("id") Long id);
}