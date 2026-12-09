package com.skillforge.competitions.client;

import com.skillforge.competitions.dto.EvaluationResponse;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "${skillforge.services.evaluations:ms-evaluations}",
        path = "/internal/v1/evaluations",
        configuration = EvaluationFeignConfig.class,
        fallbackFactory = EvaluationFallbackFactory.class
)
public interface EvaluationClient {

    @GetMapping("/{id}/statut")
    EvaluationResponse getEvaluationStatut(
            @PathVariable("id") String id
    );
}