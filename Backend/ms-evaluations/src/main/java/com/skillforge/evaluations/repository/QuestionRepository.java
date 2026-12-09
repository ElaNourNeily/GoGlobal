package com.skillforge.evaluations.repository;

import com.skillforge.evaluations.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface QuestionRepository extends JpaRepository<Question, UUID> {

    /**
     * Rechercher les questions d'une évaluation donnée, triées par ordre.
     */
    List<Question> findByEvaluationIdOrderByOrdreAsc(UUID evaluationId);
}
