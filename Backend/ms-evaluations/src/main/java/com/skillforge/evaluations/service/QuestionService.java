package com.skillforge.evaluations.service;

import com.skillforge.evaluations.dto.QuestionRequest;
import com.skillforge.evaluations.dto.QuestionResponse;
import com.skillforge.evaluations.entity.Evaluation;
import com.skillforge.evaluations.entity.EvaluationStatut;
import com.skillforge.evaluations.entity.Question;
import com.skillforge.evaluations.exception.ConflictException;
import com.skillforge.evaluations.exception.ResourceNotFoundException;
import com.skillforge.evaluations.mapper.EvaluationMapper;
import com.skillforge.evaluations.repository.QuestionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class QuestionService {

    private static final Logger log = LoggerFactory.getLogger(QuestionService.class);

    private final QuestionRepository questionRepository;
    private final EvaluationService evaluationService;

    public QuestionService(QuestionRepository questionRepository, EvaluationService evaluationService) {
        this.questionRepository = questionRepository;
        this.evaluationService = evaluationService;
    }

    @Transactional(readOnly = true)
    public List<QuestionResponse> findAll(UUID evaluationId) {
        if (evaluationId != null) {
            return questionRepository.findByEvaluationIdOrderByOrdreAsc(evaluationId).stream()
                    .map(EvaluationMapper::toResponse)
                    .toList();
        }
        return questionRepository.findAll().stream()
                .map(EvaluationMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public QuestionResponse findById(UUID id) {
        return EvaluationMapper.toResponse(getQuestion(id));
    }

    public QuestionResponse create(QuestionRequest request) {
        log.info("Creating new question for evaluation: {}", request.evaluationId());
        log.debug("Question details: enonce={}, points={}, ordre={}", 
            request.enonce(), request.points(), request.ordre());
        
        Evaluation evaluation = evaluationService.getEvaluation(request.evaluationId());
        log.debug("Found evaluation: {}", evaluation.getTitre());
        
        Question question = new Question();
        EvaluationMapper.updateEntity(question, request, evaluation);
        
        log.debug("Saving question to database...");
        try {
            Question saved = questionRepository.save(question);
            log.info("Question saved successfully with id: {}", saved.getId());
            return EvaluationMapper.toResponse(saved);
        } catch (Exception e) {
            log.error("Failed to save question", e);
            throw e;
        }
    }

    public QuestionResponse update(UUID id, QuestionRequest request) {
        Question question = getQuestion(id);
        Evaluation evaluation = evaluationService.getEvaluation(request.evaluationId());
        EvaluationMapper.updateEntity(question, request, evaluation);
        return EvaluationMapper.toResponse(question);
    }

    /**
     * Supprime une question UNIQUEMENT si son évaluation est en statut BROUILLON.
     */
    public void delete(UUID id) {
        Question question = getQuestion(id);
        if (question.getEvaluation().getStatut() != EvaluationStatut.BROUILLON) {
            throw new ConflictException("Cannot delete question from a published evaluation");
        }
        questionRepository.delete(question);
    }

    public Question getQuestion(UUID id) {
        return questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Question", id));
    }
}
