package com.skillforge.evaluations.service;

import com.skillforge.evaluations.dto.GenererQuestionnaireResponse;
import com.skillforge.evaluations.dto.TentativeResponse;
import com.skillforge.evaluations.entity.*;
import com.skillforge.evaluations.producer.AssessmentEventProducer;
import com.skillforge.evaluations.repository.QuestionRepository;
import com.skillforge.evaluations.repository.TentativeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires pour les algorithmes avancés du service Tentative (version simplifiée).
 * - genererQuestionnaire : génération du questionnaire sans bonnes réponses + questions_ids
 * - corriger : calcul du score UNIQUEMENT sur questions_ids + validation stricte
 */
@ExtendWith(MockitoExtension.class)
class TentativeServiceTest {

    @Mock
    private TentativeRepository tentativeRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private EvaluationService evaluationService;

    @Mock
    private AssessmentEventProducer eventProducer;

    @InjectMocks
    private TentativeService tentativeService;

    private Evaluation evaluation;
    private List<Question> questions;
    private UUID evaluationId;
    private UUID userId;

    @BeforeEach
    void setUp() {
        evaluationId = UUID.randomUUID();
        userId = UUID.randomUUID();

        evaluation = new Evaluation();
        evaluation.setId(evaluationId);
        evaluation.setTitre("Test Evaluation");
        evaluation.setScoreMinimum(50.0);
        evaluation.setFormationRef(UUID.randomUUID());

        // Créer 3 questions avec options JSON
        questions = new ArrayList<>();
        
        Question q1 = new Question();
        q1.setId(UUID.randomUUID());
        q1.setEvaluation(evaluation);
        q1.setEnonce("Question 1");
        Map<String, String> options1 = new LinkedHashMap<>();
        options1.put("A", "Option A");
        options1.put("B", "Option B");
        q1.setOptions(options1);
        q1.setBonneReponse("A");
        q1.setPoints(10.0);
        q1.setOrdre(1);
        questions.add(q1);

        Question q2 = new Question();
        q2.setId(UUID.randomUUID());
        q2.setEvaluation(evaluation);
        q2.setEnonce("Question 2");
        Map<String, String> options2 = new LinkedHashMap<>();
        options2.put("A", "Vrai");
        options2.put("B", "Faux");
        q2.setOptions(options2);
        q2.setBonneReponse("A");
        q2.setPoints(10.0);
        q2.setOrdre(2);
        questions.add(q2);

        Question q3 = new Question();
        q3.setId(UUID.randomUUID());
        q3.setEvaluation(evaluation);
        q3.setEnonce("Question 3");
        Map<String, String> options3 = new LinkedHashMap<>();
        options3.put("A", "Option X");
        options3.put("B", "Option Y");
        q3.setOptions(options3);
        q3.setBonneReponse("B");
        q3.setPoints(10.0);
        q3.setOrdre(3);
        questions.add(q3);
    }

    @Test
    @DisplayName("genererQuestionnaire - Doit créer tentative avec questions_ids")
    void testGenererQuestionnaire() {
        // Arrange
        when(evaluationService.getEvaluation(evaluationId)).thenReturn(evaluation);
        when(questionRepository.findByEvaluationIdOrderByOrdreAsc(evaluationId)).thenReturn(questions);
        
        Tentative tentativeSaved = new Tentative();
        tentativeSaved.setId(UUID.randomUUID());
        tentativeSaved.setEvaluationId(evaluationId);
        tentativeSaved.setUserId(userId);
        tentativeSaved.setStatut(TentativeStatut.EN_COURS);
        List<String> questionsIds = new ArrayList<>();
        questionsIds.add(questions.get(0).getId().toString());
        questionsIds.add(questions.get(1).getId().toString());
        questionsIds.add(questions.get(2).getId().toString());
        tentativeSaved.setQuestionsIds(questionsIds);
        
        when(tentativeRepository.save(any(Tentative.class))).thenReturn(tentativeSaved);

        // Act
        GenererQuestionnaireResponse result = tentativeService.genererQuestionnaire(evaluationId, userId);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.tentativeId()).isEqualTo(tentativeSaved.getId());
        assertThat(result.evaluationId()).isEqualTo(evaluationId);
        assertThat(result.questions()).hasSize(3);
        assertThat(result.questions().get(0).enonce()).isEqualTo("Question 1");
        
        verify(tentativeRepository, times(1)).save(argThat(t -> 
            t.getQuestionsIds() != null && t.getQuestionsIds().size() == 3
        ));
    }

    @Test
    @DisplayName("corriger - Score 100% doit être VALIDEE")
    void testCorrigerScore100() {
        // Arrange
        UUID tentativeId = UUID.randomUUID();
        Tentative tentative = new Tentative();
        tentative.setId(tentativeId);
        tentative.setEvaluationId(evaluationId);
        tentative.setUserId(userId);
        tentative.setStatut(TentativeStatut.EN_COURS);
        
        // questions_ids (liste des questions tirées)
        List<String> questionsIds = List.of(
            questions.get(0).getId().toString(),
            questions.get(1).getId().toString(),
            questions.get(2).getId().toString()
        );
        tentative.setQuestionsIds(questionsIds);
        
        // Réponses (toutes correctes)
        Map<String, String> reponses = new HashMap<>();
        reponses.put(questions.get(0).getId().toString(), "A");  // Correct
        reponses.put(questions.get(1).getId().toString(), "A");  // Correct
        reponses.put(questions.get(2).getId().toString(), "B");  // Correct
        tentative.setReponses(reponses);

        when(tentativeRepository.findById(tentativeId)).thenReturn(Optional.of(tentative));
        when(evaluationService.getEvaluation(evaluationId)).thenReturn(evaluation);
        when(questionRepository.findAllById(any())).thenReturn(questions);

        // Act
        TentativeResponse result = tentativeService.corriger(tentativeId);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.score()).isEqualTo(100.0);
        assertThat(result.statut()).isEqualTo(TentativeStatut.VALIDEE);
        
        // Vérifier que l'événement RabbitMQ a été publié
        verify(eventProducer, times(1)).publishAssessmentValidated(any());
    }

    @Test
    @DisplayName("corriger - Score 33% doit être CORRIGEE")
    void testCorrigerScore33() {
        // Arrange
        UUID tentativeId = UUID.randomUUID();
        Tentative tentative = new Tentative();
        tentative.setId(tentativeId);
        tentative.setEvaluationId(evaluationId);
        tentative.setUserId(userId);
        tentative.setStatut(TentativeStatut.EN_COURS);
        
        List<String> questionsIds = List.of(
            questions.get(0).getId().toString(),
            questions.get(1).getId().toString(),
            questions.get(2).getId().toString()
        );
        tentative.setQuestionsIds(questionsIds);
        
        // 1 bonne réponse sur 3
        Map<String, String> reponses = new HashMap<>();
        reponses.put(questions.get(0).getId().toString(), "A");  // Correct
        reponses.put(questions.get(1).getId().toString(), "B");  // Incorrect
        reponses.put(questions.get(2).getId().toString(), "A");  // Incorrect
        tentative.setReponses(reponses);

        when(tentativeRepository.findById(tentativeId)).thenReturn(Optional.of(tentative));
        when(evaluationService.getEvaluation(evaluationId)).thenReturn(evaluation);
        when(questionRepository.findAllById(any())).thenReturn(questions);

        // Act
        TentativeResponse result = tentativeService.corriger(tentativeId);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.score()).isEqualTo(33.33); // 1/3 * 100
        assertThat(result.statut()).isEqualTo(TentativeStatut.CORRIGEE); // < 50%
        
        // Pas d'événement RabbitMQ (score < scoreMinimum)
        verify(eventProducer, never()).publishAssessmentValidated(any());
    }
}
