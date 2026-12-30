package com.skillforge.ms5.client;
import com.skillforge.ms5.api.ApiDtos.ResultatVerificationResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;
@FeignClient(name="ms4-evaluations",url="${MS4_BASE_URL:}")
public interface EvaluationClient {
  @GetMapping("/internal/v1/resultats/{id}/verification")
  ResultatVerificationResponse verifier(@PathVariable("id") UUID id);
}
