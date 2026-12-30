package com.skillforge.competitions.repositories;

import com.skillforge.competitions.entities.Participation;
import com.skillforge.competitions.enums.EtatParticipation;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ParticipationRepository
        extends JpaRepository<Participation, Long>,
        JpaSpecificationExecutor<Participation> {

    boolean existsByDefi_IdAndUserId(Long defiId, String userId);

    boolean existsByDefi_Id(Long defiId);

    boolean existsByDefi_Competition_Id(Long competitionId);

    boolean existsByDefi_Competition_IdAndStatut(
            Long competitionId,
            EtatParticipation statut
    );

    List<Participation> findByDefi_Id(Long defiId);

    List<Participation> findByDefi_Competition_Id(Long competitionId);

    @Query("""
        SELECT p.defi.competition.id
        FROM Participation p
        WHERE p.id = :id
        """)
    Optional<Long> findCompetitionId(@Param("id") Long id);

    @Query("""
        SELECT COUNT(DISTINCT p.userId)
        FROM Participation p
        WHERE p.defi.competition.id = :competitionId
        AND p.statut <> :annulee
        """)
    long countParticipants(
            @Param("competitionId") Long competitionId,
            @Param("annulee") EtatParticipation annulee
    );

    boolean existsByDefi_Competition_IdAndUserIdAndStatutNot(
            Long competitionId,
            String userId,
            EtatParticipation statut
    );

    interface LigneClassement {
        String getUserId();
        Long getNombreDefisValides();
        BigDecimal getScoreBrutTotal();
        BigDecimal getPenaliteTotale();
        BigDecimal getScoreFinalTotal();
        Long getTempsTotal();
    }

    @Query("""
        SELECT p.userId AS userId,
               COUNT(p) AS nombreDefisValides,
               SUM(p.score) AS scoreBrutTotal,
               SUM(p.penalite) AS penaliteTotale,
               SUM(p.scoreFinal) AS scoreFinalTotal,
               SUM(p.tempsRealisation) AS tempsTotal
        FROM Participation p
        JOIN p.defi d
        WHERE d.competition.id = :competitionId
        AND p.statut = :statut
        AND (:manche IS NULL OR d.manche = :manche)
        AND (:defiId IS NULL OR d.id = :defiId)
        GROUP BY p.userId
        """)
    List<LigneClassement> calculerClassement(
            @Param("competitionId") Long competitionId,
            @Param("statut") EtatParticipation statut,
            @Param("manche") Integer manche,
            @Param("defiId") Long defiId
    );
}