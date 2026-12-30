package com.skillforge.competitions.repositories;

import com.skillforge.competitions.entities.Defi;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DefiRepository
        extends JpaRepository<Defi, Long>,
        JpaSpecificationExecutor<Defi> {

    List<Defi> findByCompetition_IdOrderByIdAsc(Long competitionId);

    boolean existsByCompetition_Id(Long competitionId);

    @Query("""
        SELECT d.competition.id
        FROM Defi d
        WHERE d.id = :id
        """)
    Optional<Long> findCompetitionId(@Param("id") Long id);
}