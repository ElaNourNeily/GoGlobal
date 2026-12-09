package com.skillforge.evaluations.controller;

import com.skillforge.evaluations.dto.EvaluationStatutDTO;
import com.skillforge.evaluations.dto.ResultatVerificationDTO;
import com.skillforge.evaluations.entity.Evaluation;
import com.skillforge.evaluations.entity.Tentative;
import com.skillforge.evaluations.entity.TentativeStatut;
import com.skillforge.evaluations.service.EvaluationService;
import com.skillforge.evaluations.service.TentativeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Endpoints REST internes pour la communication synchrone entre microservices.
 * Ces endpoints NE SONT PAS exposés via la Gateway (filtrage par préfixe /internal/**).
 * Accès réservé aux autres microservices (MS2, MS5) avec authentification SERVICE.
 */
@RestController
@RequestMapping("/internal/v1")
public class InternalEvaluationController {

    private final EvaluationService evaluationService;
    private final TentativeService tentativeService;

    public InternalEvaluationController(EvaluationService evaluationService, TentativeService tentativeService) {
        this.evaluationService = evaluationService;
        this.tentativeService = tentativeService;
    }

    /**
     * MS2-Challenges : Vérifie qu'une évaluation existe et obtient son statut.
     * Utilisé avant de lier une évaluation à un challenge.
     * Retourne 200 + détails, ou 404 si l'évaluation n'existe pas.
     */
    @GetMapping("/evaluations/{id}/statut")
    public ResponseEntity<EvaluationStatutDTO> getEvaluationStatut(@PathVariable UUID id) {
        Evaluation evaluation = evaluationService.getEvaluation(id);
        
        EvaluationStatutDTO dto = new EvaluationStatutDTO(
                evaluation.getId(),
                evaluation.getTitre(),
                evaluation.getStatut(),
                evaluation.getFormationRef(),
                evaluation.getDureeMinutes(),
                evaluation.getScoreMinimum(),
                evaluation.getQuestions().size(),
                evaluation.getUpdatedAt()
        );
        
        return ResponseEntity.ok(dto);
    }

    /**
     * MS5-Certifications : Vérifie l'éligibilité d'une tentative pour certification.
     * Retourne eligible=true si la tentative est VALIDEE avec score >= scoreMinimum.
     * Utilisé pour vérifier qu'un candidat peut obtenir une certification manuelle.
     */
    @GetMapping("/resultats/{id}/verification")
    public ResponseEntity<ResultatVerificationDTO> verifierResultat(@PathVariable UUID id) {
        Tentative tentative = tentativeService.getTentative(id);
        Evaluation evaluation = evaluationService.getEvaluation(tentative.getEvaluationId());
        
        boolean eligible = tentative.getStatut() == TentativeStatut.VALIDEE 
                && tentative.getScore() >= evaluation.getScoreMinimum();
        
        ResultatVerificationDTO dto = new ResultatVerificationDTO(
                tentative.getId(),
                evaluation.getId(),
                evaluation.getTitre(),
                tentative.getUserId(),
                evaluation.getFormationRef(),
                tentative.getScore(),
                evaluation.getScoreMinimum(),
                tentative.getStatut(),
                tentative.getDateFin(),
                eligible
        );
        
        return ResponseEntity.ok(dto);
    }
}
