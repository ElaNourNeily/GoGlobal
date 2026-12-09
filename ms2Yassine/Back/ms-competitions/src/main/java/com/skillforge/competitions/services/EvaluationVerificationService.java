package com.skillforge.competitions.services;

import com.skillforge.competitions.client.EvaluationClient;
import com.skillforge.competitions.dto.EvaluationResponse;
import com.skillforge.competitions.exceptions.BusinessException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EvaluationVerificationService {

    private final EvaluationClient evaluationClient;

    public EvaluationResponse verifier(String evaluationRef) {

        if (evaluationRef == null
                || evaluationRef.isBlank()) {

            throw BusinessException.badRequest(
                    "La reference de l'evaluation est obligatoire."
            );
        }

        evaluationRef = evaluationRef.trim();

        log.info(
                "Verification de l'evaluation {} dans MS4.",
                evaluationRef
        );

        EvaluationResponse evaluation =
                evaluationClient.getEvaluationStatut(
                        evaluationRef
                );

        if (evaluation == null
                || evaluation.id() == null
                || evaluation.statut() == null
                || !evaluationRef.equals(evaluation.id())) {

            throw new BusinessException(
                    HttpStatus.BAD_GATEWAY,
                    "Reponse invalide recue depuis MS4."
            );
        }

        if (!"PUBLIEE".equalsIgnoreCase(
                evaluation.statut())) {

            throw BusinessException.conflict(
                    "L'evaluation n'est pas encore publiee."
            );
        }

        log.info(
                "Evaluation {} validee avec succes.",
                evaluationRef
        );

        return evaluation;
    }
}