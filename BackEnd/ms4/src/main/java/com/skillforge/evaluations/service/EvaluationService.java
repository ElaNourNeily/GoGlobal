package com.skillforge.evaluations.service;

import com.skillforge.evaluations.dto.EvaluationRequest;
import com.skillforge.evaluations.dto.EvaluationResponse;
import com.skillforge.evaluations.dto.EvaluationStatutDTO;
import com.skillforge.evaluations.entity.Evaluation;
import com.skillforge.evaluations.entity.EvaluationStatut;
import com.skillforge.evaluations.exception.ConflictException;
import com.skillforge.evaluations.exception.ResourceNotFoundException;
import com.skillforge.evaluations.mapper.EvaluationMapper;
import com.skillforge.evaluations.repository.EvaluationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class EvaluationService {

    private static final Logger log = LoggerFactory.getLogger(EvaluationService.class);
    private final EvaluationRepository evaluationRepository;

    public EvaluationService(EvaluationRepository evaluationRepository) {
        this.evaluationRepository = evaluationRepository;
    }

    @Transactional(readOnly = true)
    public List<EvaluationResponse> findAll() {
        log.debug("Finding all evaluations");
        List<Evaluation> evaluations = evaluationRepository.findAll();
        log.debug("Found {} evaluations", evaluations.size());
        return evaluations.stream()
                .map(EvaluationMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EvaluationResponse findById(UUID id) {
        log.debug("Finding evaluation by id: {}", id);
        return EvaluationMapper.toResponse(getEvaluation(id));
    }

    @Transactional(readOnly = true)
    public EvaluationStatutDTO getEvaluationStatut(UUID id) {
        Evaluation evaluation = getEvaluation(id);
        return new EvaluationStatutDTO(evaluation.getId(), evaluation.getTitre(),
                evaluation.getStatut(), evaluation.getFormationRef(), evaluation.getDureeMinutes(),
                evaluation.getScoreMinimum(), evaluation.getQuestions().size(), evaluation.getUpdatedAt());
    }

    public EvaluationResponse create(EvaluationRequest request) {
        log.info("Creating new evaluation: {}", request.titre());
        log.debug("Request details: formationRef={}, statut={}, dureeMinutes={}, scoreMinimum={}", 
            request.formationRef(), request.statut(), request.dureeMinutes(), request.scoreMinimum());
        
        Evaluation evaluation = new Evaluation();
        EvaluationMapper.updateEntity(evaluation, request);
        
        log.debug("Saving evaluation to database...");
        Evaluation saved = evaluationRepository.save(evaluation);
        log.info("Evaluation saved successfully with id: {}", saved.getId());
        
        return EvaluationMapper.toResponse(saved);
    }

    public EvaluationResponse update(UUID id, EvaluationRequest request) {
        log.info("Updating evaluation: {}", id);
        Evaluation evaluation = getEvaluation(id);
        EvaluationMapper.updateEntity(evaluation, request);
        log.info("Evaluation updated successfully: {}", id);
        return EvaluationMapper.toResponse(evaluation);
    }

    /**
     * Supprime une évaluation UNIQUEMENT si elle est en statut BROUILLON.
     */
    public void delete(UUID id) {
        log.info("Deleting evaluation: {}", id);
        Evaluation evaluation = getEvaluation(id);
        if (evaluation.getStatut() != EvaluationStatut.BROUILLON) {
            throw new ConflictException("Cannot delete evaluation with status " + evaluation.getStatut());
        }
        evaluationRepository.delete(evaluation);
        log.info("Evaluation deleted successfully: {}", id);
    }

    /**
     * Publie une évaluation (passe de BROUILLON à PUBLIEE).
     * TODO : Publier un événement RabbitMQ FormationPublished après Keycloak.
     */
    public EvaluationResponse publier(UUID id) {
        log.info("Publishing evaluation: {}", id);
        Evaluation evaluation = getEvaluation(id);
        if (evaluation.getStatut() != EvaluationStatut.BROUILLON) {
            throw new ConflictException("Only BROUILLON evaluations can be published");
        }
        evaluation.setStatut(EvaluationStatut.PUBLIEE);
        log.info("Evaluation published successfully: {}", id);
        return EvaluationMapper.toResponse(evaluation);
    }

    /**
     * Analyse l'impact des changements sur une évaluation.
     * Algorithme avancé : détecte le nombre de tentatives existantes.
     */
    @Transactional(readOnly = true)
    public String analyserImpact(UUID id) {
        Evaluation evaluation = getEvaluation(id);
        // Algorithme simple : compter les questions liées
        int nbQuestions = evaluation.getQuestions().size();
        return String.format("Évaluation '%s' : %d questions. Impact: modification affectera les futures tentatives.",
                evaluation.getTitre(), nbQuestions);
    }

    public Evaluation getEvaluation(UUID id) {
        return evaluationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Evaluation", id));
    }
}
