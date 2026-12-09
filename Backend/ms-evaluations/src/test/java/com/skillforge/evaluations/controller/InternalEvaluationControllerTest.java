package com.skillforge.evaluations.controller;

import com.skillforge.evaluations.entity.Evaluation;
import com.skillforge.evaluations.entity.EvaluationStatut;
import com.skillforge.evaluations.entity.Tentative;
import com.skillforge.evaluations.entity.TentativeStatut;
import com.skillforge.evaluations.exception.ResourceNotFoundException;
import com.skillforge.evaluations.service.EvaluationService;
import com.skillforge.evaluations.service.TentativeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tests unitaires pour les endpoints REST internes (communication inter-microservices).
 * Ces tests vérifient uniquement la logique du contrôleur SANS sécurité Keycloak.
 * Les tests d'intégration avec Keycloak seront ajoutés dans la Partie 3.
 */
@WebMvcTest(InternalEvaluationController.class)
class InternalEvaluationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EvaluationService evaluationService;

    @MockBean
    private TentativeService tentativeService;

    @Test
    void getEvaluationStatut_shouldReturn200_whenEvaluationExists() throws Exception {
        // Given
        UUID evaluationId = UUID.randomUUID();
        UUID formationRef = UUID.randomUUID();
        
        Evaluation evaluation = new Evaluation();
        evaluation.setId(evaluationId);
        evaluation.setTitre("Java Basics");
        evaluation.setStatut(EvaluationStatut.PUBLIEE);
        evaluation.setFormationRef(formationRef);
        evaluation.setDureeMinutes(60);
        evaluation.setScoreMinimum(70.0);
        evaluation.setQuestions(new ArrayList<>());
        evaluation.setUpdatedAt(LocalDateTime.now());
        
        when(evaluationService.getEvaluation(evaluationId)).thenReturn(evaluation);

        // When & Then
        mockMvc.perform(get("/internal/v1/evaluations/{id}/statut", evaluationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(evaluationId.toString()))
                .andExpect(jsonPath("$.titre").value("Java Basics"))
                .andExpect(jsonPath("$.statut").value("PUBLIEE"))
                .andExpect(jsonPath("$.scoreMinimum").value(70.0))
                .andExpect(jsonPath("$.nombreQuestions").value(0));
    }

    @Test
    void getEvaluationStatut_shouldReturn404_whenEvaluationNotFound() throws Exception {
        // Given
        UUID evaluationId = UUID.randomUUID();
        when(evaluationService.getEvaluation(evaluationId))
                .thenThrow(new ResourceNotFoundException("Evaluation", evaluationId));

        // When & Then
        mockMvc.perform(get("/internal/v1/evaluations/{id}/statut", evaluationId))
                .andExpect(status().isNotFound());
    }

    @Test
    void verifierResultat_shouldReturnEligibleTrue_whenTentativeIsValidee() throws Exception {
        // Given
        UUID tentativeId = UUID.randomUUID();
        UUID evaluationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID formationRef = UUID.randomUUID();
        
        Tentative tentative = new Tentative();
        tentative.setId(tentativeId);
        tentative.setEvaluationId(evaluationId);
        tentative.setUserId(userId);
        tentative.setScore(85.0);
        tentative.setStatut(TentativeStatut.VALIDEE);
        tentative.setDateFin(LocalDateTime.now());
        
        Evaluation evaluation = new Evaluation();
        evaluation.setId(evaluationId);
        evaluation.setTitre("Spring Boot Advanced");
        evaluation.setFormationRef(formationRef);
        evaluation.setScoreMinimum(70.0);
        
        when(tentativeService.getTentative(tentativeId)).thenReturn(tentative);
        when(evaluationService.getEvaluation(evaluationId)).thenReturn(evaluation);

        // When & Then
        mockMvc.perform(get("/internal/v1/resultats/{id}/verification", tentativeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tentativeId").value(tentativeId.toString()))
                .andExpect(jsonPath("$.score").value(85.0))
                .andExpect(jsonPath("$.scoreMinimum").value(70.0))
                .andExpect(jsonPath("$.statut").value("VALIDEE"))
                .andExpect(jsonPath("$.eligible").value(true));
    }

    @Test
    void verifierResultat_shouldReturnEligibleFalse_whenScoreTooLow() throws Exception {
        // Given
        UUID tentativeId = UUID.randomUUID();
        UUID evaluationId = UUID.randomUUID();
        
        Tentative tentative = new Tentative();
        tentative.setId(tentativeId);
        tentative.setEvaluationId(evaluationId);
        tentative.setUserId(UUID.randomUUID());
        tentative.setScore(50.0);  // Inférieur au minimum
        tentative.setStatut(TentativeStatut.CORRIGEE);
        tentative.setDateFin(LocalDateTime.now());
        
        Evaluation evaluation = new Evaluation();
        evaluation.setId(evaluationId);
        evaluation.setTitre("Test Formation");
        evaluation.setFormationRef(UUID.randomUUID());
        evaluation.setScoreMinimum(70.0);
        
        when(tentativeService.getTentative(tentativeId)).thenReturn(tentative);
        when(evaluationService.getEvaluation(evaluationId)).thenReturn(evaluation);

        // When & Then
        mockMvc.perform(get("/internal/v1/resultats/{id}/verification", tentativeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(50.0))
                .andExpect(jsonPath("$.statut").value("CORRIGEE"))
                .andExpect(jsonPath("$.eligible").value(false));
    }

    @Test
    void verifierResultat_shouldReturn404_whenTentativeNotFound() throws Exception {
        // Given
        UUID tentativeId = UUID.randomUUID();
        when(tentativeService.getTentative(tentativeId))
                .thenThrow(new ResourceNotFoundException("Tentative", tentativeId));

        // When & Then
        mockMvc.perform(get("/internal/v1/resultats/{id}/verification", tentativeId))
                .andExpect(status().isNotFound());
    }
}
