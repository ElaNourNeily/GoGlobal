package com.skillforge.competitions.client;

import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms-evaluations")
public interface EvaluationClient {
    @GetMapping("/internal/v1/evaluations/{id}/statut")
    EvaluationStatus status(@PathVariable("id") UUID id);

    record EvaluationStatus(UUID id, String statut) {}
}
