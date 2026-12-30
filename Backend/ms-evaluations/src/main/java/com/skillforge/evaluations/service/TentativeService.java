package com.skillforge.evaluations.service;

import com.skillforge.evaluations.dto.GenererQuestionnaireResponse;
import com.skillforge.evaluations.dto.QuestionResponse;
import com.skillforge.evaluations.dto.TentativeRequest;
import com.skillforge.evaluations.dto.TentativeResponse;
import com.skillforge.evaluations.entity.Evaluation;
import com.skillforge.evaluations.entity.Question;
import com.skillforge.evaluations.entity.Tentative;
import com.skillforge.evaluations.entity.TentativeStatut;
import com.skillforge.evaluations.event.AssessmentValidatedEvent;
import com.skillforge.evaluations.exception.ResourceNotFoundException;
import com.skillforge.evaluations.mapper.EvaluationMapper;
import com.skillforge.evaluations.producer.AssessmentEventProducer;
import com.skillforge.evaluations.repository.QuestionRepository;
import com.skillforge.evaluations.repository.TentativeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional
public class TentativeService {

    private final TentativeRepository tentativeRepository;
    private final QuestionRepository questionRepository;
    private final EvaluationService evaluationService;
    private final AssessmentEventProducer eventProducer;

    public TentativeService(TentativeRepository tentativeRepository,
                           QuestionRepository questionRepository,
                           EvaluationService evaluationService,
                           @Autowired(required = false) AssessmentEventProducer eventProducer) {
        this.tentativeRepository = tentativeRepository;
        this.questionRepository = questionRepository;
        this.evaluationService = evaluationService;
        this.eventProducer = eventProducer;
    }
    private final EvaluationService evaluationService;
    private final AssessmentEventProducer eventProducer;

    public TentativeService(TentativeRepository tentativeRepository,
                            QuestionRepository questionRepository,
                            EvaluationService evaluationService,
                            AssessmentEventProducer eventProducer) {
        this.tentativeRepository = tentativeRepository;
        this.questionRepository = questionRepository;
        this.evaluationService = evaluationService;
        this.eventProducer = eventProducer;
    }

    /**
     * ALGORITHME AVANCÉ 1 : Génère un questionnaire pour un étudiant.
     * - Récupère toutes les questions de l'évaluation.
     * - Crée une nouvelle tentative EN_COURS avec questions_ids (liste ordonnée des IDs).
     * - Retourne les questions SANS les bonnes réponses.
     */
    public GenererQuestionnaireResponse genererQuestionnaire(UUID evaluationId, UUID userId) {
        Evaluation evaluation = evaluationService.getEvaluation(evaluationId);
        
        // Récupérer toutes les questions de l'évaluation
        List<Question> questions = questionRepository.findByEvaluationIdOrderByOrdreAsc(evaluationId);
        
        if (questions.isEmpty()) {
            throw new ResourceNotFoundException("No questions found for evaluation " + evaluationId);
        }

        // Créer une nouvelle tentative EN_COURS avec la liste des IDs des questions tirées
        Tentative tentative = new Tentative();
        tentative.setEvaluationId(evaluationId);
        tentative.setUserId(userId);
        tentative.setDateDebut(LocalDateTime.now());
        tentative.setStatut(TentativeStatut.EN_COURS);
        
        // Stocker les IDs des questions dans questions_ids (ordre préservé)
        List<String> questionsIds = questions.stream()
                .map(q -> q.getId().toString())
                .toList();
        tentative.setQuestionsIds(questionsIds);
        
        tentative = tentativeRepository.save(tentative);

        // Convertir les questions en DTO public (sans bonnes réponses)
        List<QuestionResponse> questionResponses = questions.stream()
                .map(EvaluationMapper::toResponse)
                .toList();

        return new GenererQuestionnaireResponse(tentative.getId(), evaluationId, questionResponses);
    }

    /**
     * ALGORITHME AVANCÉ 2 : Corrige les réponses d'une tentative.
     * - Calcule le score en comparant les réponses aux bonnes réponses.
     * - Corrige UNIQUEMENT les questions dans questions_ids (celles tirées à genererQuestionnaire).
     * - Réponse manquante = 0 points.
     * - Retourne 400 BAD REQUEST si une réponse concerne une question qui n'est PAS dans questions_ids.
     * - Passe au statut CORRIGEE.
     * - Si score >= scoreMinimum, passe au statut VALIDEE.
     * - Publie un événement AssessmentValidated vers RabbitMQ si VALIDEE.
     */
    public TentativeResponse corriger(UUID tentativeId) {
        Tentative tentative = getTentative(tentativeId);
        Evaluation evaluation = evaluationService.getEvaluation(tentative.getEvaluationId());
        
        // Validation : vérifier que questions_ids n'est pas vide
        if (tentative.getQuestionsIds() == null || tentative.getQuestionsIds().isEmpty()) {
            throw new IllegalStateException("Tentative has no questions_ids (not generated by genererQuestionnaire)");
        }
        
        // Récupérer UNIQUEMENT les questions de cette tentative (questions_ids)
        List<UUID> questionUuids = tentative.getQuestionsIds().stream()
                .map(UUID::fromString)
                .toList();
        List<Question> questions = questionRepository.findAllById(questionUuids);
        
        if (questions.isEmpty()) {
            throw new ResourceNotFoundException("No questions found for tentative " + tentativeId);
        }
        
        // Map pour accès rapide : questionId -> Question
        Map<UUID, Question> questionMap = questions.stream()
                .collect(java.util.stream.Collectors.toMap(Question::getId, q -> q));
        
        // Validation : vérifier qu'aucune réponse ne concerne une question hors questions_ids
        Map<String, String> reponses = tentative.getReponses();
        if (reponses != null) {
            for (String questionIdStr : reponses.keySet()) {
                try {
                    UUID questionId = UUID.fromString(questionIdStr);
                    if (!questionUuids.contains(questionId)) {
                        throw new IllegalArgumentException(
                            "Answer refers to question " + questionId + " which is not in this attempt's questions_ids");
                    }
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException("Invalid question ID in answers: " + questionIdStr, e);
                }
            }
        }

        double totalPoints = 0.0;
        double scoreObtenu = 0.0;

        // Calculer le score UNIQUEMENT sur les questions de questions_ids
        for (Question question : questions) {
            totalPoints += question.getPoints();
            String reponseEtudiant = tentative.getReponses().get(question.getId().toString());
            
            // Si pas de réponse → 0 points (réponse manquante)
            if (reponseEtudiant != null && reponseEtudiant.equals(question.getBonneReponse())) {
                scoreObtenu += question.getPoints();
            }
        }

        // Convertir en pourcentage (0-100)
        double scorePourcentage = totalPoints > 0 ? (scoreObtenu / totalPoints) * 100 : 0.0;
        tentative.setScore(Math.round(scorePourcentage * 100.0) / 100.0); // Arrondi à 2 décimales
        tentative.setDateFin(LocalDateTime.now());
        tentative.setStatut(TentativeStatut.CORRIGEE);

        // Si score >= scoreMinimum, valider la tentative ET publier l'événement
        if (tentative.getScore() >= evaluation.getScoreMinimum()) {
            tentative.setStatut(TentativeStatut.VALIDEE);
            
            // Publier événement RabbitMQ APRÈS sauvegarde en DB (transaction commit)
            AssessmentValidatedEvent event = AssessmentValidatedEvent.from(
                    tentative.getId(),
                    evaluation.getId(),
                    tentative.getUserId(),
                    evaluation.getFormationRef(),
                    tentative.getScore(),
                    evaluation.getScoreMinimum()
            );
            if (eventProducer != null) {
                try {
                    eventProducer.publishAssessmentValidated(event);
                } catch (Exception e) {
                    // Log but don't fail - RabbitMQ is optional
                    System.err.println("RabbitMQ event publish failed (optional): " + e.getMessage());
                }
            }
        }

        return EvaluationMapper.toResponse(tentative);
    }

    @Transactional(readOnly = true)
    public List<TentativeResponse> findByUser(UUID userId) {
        return tentativeRepository.findByUserId(userId).stream()
                .map(EvaluationMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TentativeResponse findById(UUID id) {
        return EvaluationMapper.toResponse(getTentative(id));
    }

    /**
     * Soumettre les réponses d'une tentative (sans correction automatique).
     */
    public TentativeResponse soumettre(UUID tentativeId, TentativeRequest request) {
        Tentative tentative = getTentative(tentativeId);
        tentative.setReponses(request.reponses());
        return EvaluationMapper.toResponse(tentative);
    }

    public Tentative getTentative(UUID id) {
        return tentativeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tentative", id));
    }
}
