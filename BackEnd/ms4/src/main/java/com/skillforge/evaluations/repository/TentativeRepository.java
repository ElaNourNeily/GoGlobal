package com.skillforge.evaluations.repository;

import com.skillforge.evaluations.entity.Tentative;
import com.skillforge.evaluations.entity.TentativeStatut;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TentativeRepository extends JpaRepository<Tentative, UUID> {

    /**
     * Rechercher les tentatives d'un utilisateur pour une évaluation.
     */
    List<Tentative> findByEvaluationIdAndUserId(UUID evaluationId, UUID userId);

    /**
     * Rechercher les tentatives d'un utilisateur.
     */
    List<Tentative> findByUserId(UUID userId);

    /**
     * Rechercher les tentatives par statut.
     */
    List<Tentative> findByStatut(TentativeStatut statut);
}
