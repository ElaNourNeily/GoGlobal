package com.skillforge.competitions.services;

import com.skillforge.competitions.client.EvaluationClient;
import com.skillforge.competitions.exceptions.BusinessException;
import feign.FeignException;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class EvaluationVerifier {
    private final EvaluationClient evaluations;

    public EvaluationVerifier(EvaluationClient evaluations) {
        this.evaluations = evaluations;
    }

    public void requirePublished(String reference) {
        if (reference == null || reference.isBlank()) {
            return;
        }
        UUID id;
        try {
            id = UUID.fromString(reference.trim());
        } catch (IllegalArgumentException ex) {
            throw BusinessException.badRequest("evaluationRef doit etre un UUID.");
        }

        EvaluationClient.EvaluationStatus status;
        try {
            status = evaluations.status(id);
        } catch (FeignException.NotFound ex) {
            throw BusinessException.conflict("Evaluation MS4 introuvable.");
        } catch (FeignException ex) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "MS4 Evaluations indisponible.");
        }

        if (status == null || !id.equals(status.id()) || !"PUBLIEE".equals(status.statut())) {
            throw BusinessException.conflict("L'evaluation doit etre publiee avant de publier le defi.");
        }
    }
}
