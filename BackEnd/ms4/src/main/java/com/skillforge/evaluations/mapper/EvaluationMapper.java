package com.skillforge.evaluations.mapper;

import com.skillforge.evaluations.dto.*;
import com.skillforge.evaluations.entity.Evaluation;
import com.skillforge.evaluations.entity.Question;
import com.skillforge.evaluations.entity.Tentative;

import java.util.Map;

/**
 * Convertit entre entités et DTOs pour le domaine Évaluations.
 */
public final class EvaluationMapper {

    private EvaluationMapper() {
    }

    // ===== EVALUATION =====

    public static void updateEntity(Evaluation evaluation, EvaluationRequest request) {
        evaluation.setTitre(request.titre().trim());
        evaluation.setDescription(request.description());
        evaluation.setFormationRef(request.formationRef());
        evaluation.setStatut(request.statut());
        evaluation.setDureeMinutes(request.dureeMinutes());
        evaluation.setScoreMinimum(request.scoreMinimum());
    }

    public static EvaluationResponse toResponse(Evaluation evaluation) {
        return new EvaluationResponse(
                evaluation.getId(),
                evaluation.getTitre(),
                evaluation.getDescription(),
                evaluation.getFormationRef(),
                evaluation.getStatut(),
                evaluation.getDureeMinutes(),
                evaluation.getScoreMinimum(),
                evaluation.getCreatedAt(),
                evaluation.getUpdatedAt()
        );
    }

    // ===== QUESTION =====

    public static void updateEntity(Question question, QuestionRequest request, Evaluation evaluation) {
        question.setEvaluation(evaluation);
        question.setEnonce(request.enonce().trim());
        
        // Convert Map to JSON string
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            String optionsJson = mapper.writeValueAsString(request.options());
            question.setOptions(optionsJson);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize options", e);
        }
        
        question.setBonneReponse(request.bonneReponse());
        question.setPoints(request.points());
        question.setOrdre(request.ordre());
    }

    /**
     * Convertit une question en DTO public (SANS la bonne réponse).
     */
    public static QuestionResponse toResponse(Question question) {
        // Convert JSON string back to Map
        Map<String, String> optionsMap;
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            optionsMap = mapper.readValue(question.getOptions(), 
                new com.fasterxml.jackson.core.type.TypeReference<java.util.LinkedHashMap<String, String>>() {});
        } catch (Exception e) {
            optionsMap = new java.util.LinkedHashMap<>();
        }
        
        return new QuestionResponse(
                question.getId(),
                question.getEvaluation().getId(),
                question.getEnonce(),
                optionsMap,
                question.getPoints(),
                question.getOrdre()
        );
    }

    // ===== TENTATIVE =====

    public static TentativeResponse toResponse(Tentative tentative) {
        return new TentativeResponse(
                tentative.getId(),
                tentative.getEvaluationId(),
                tentative.getUserId(),
                tentative.getReponses(),
                tentative.getScore(),
                tentative.getStatut(),
                tentative.getDateDebut(),
                tentative.getDateFin()
        );
    }
}
