package com.skillforge.evaluations.repository;

import com.skillforge.evaluations.entity.Evaluation;
import com.skillforge.evaluations.entity.EvaluationStatut;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EvaluationRepository extends JpaRepository<Evaluation, UUID> {

    /**
     * Rechercher les évaluations par statut.
     */
    List<Evaluation> findByStatut(EvaluationStatut statut);

    /**
     * Rechercher les évaluations par référence de formation.
     */
    List<Evaluation> findByFormationRef(UUID formationRef);
}
