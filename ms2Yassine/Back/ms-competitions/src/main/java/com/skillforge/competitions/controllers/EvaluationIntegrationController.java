package com.skillforge.competitions.controllers;

import com.skillforge.competitions.dto.EvaluationResponse;
import com.skillforge.competitions.services.EvaluationVerificationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/integrations/evaluations")
@RequiredArgsConstructor
@Tag(
        name = "Integration MS4",
        description = "Communication synchrone resiliente"
)
public class EvaluationIntegrationController {

    private final EvaluationVerificationService service;

    @GetMapping("/{id}/verifier")

    @Operation(
            summary = "Verifier une evaluation dans MS4",
            description = """
                    Communication synchrone avec :
                    OpenFeign, Eureka, LoadBalancer,
                    Retry, Circuit Breaker et Fallback.
                    """
    )

    @ApiResponses(value = {

            @ApiResponse(
                    responseCode = "200",
                    description = "Evaluation valide"
            ),

            @ApiResponse(
                    responseCode = "400",
                    description = "Reference invalide"
            ),

            @ApiResponse(
                    responseCode = "404",
                    description = "Evaluation introuvable"
            ),

            @ApiResponse(
                    responseCode = "409",
                    description = "Evaluation non publiee"
            ),

            @ApiResponse(
                    responseCode = "502",
                    description = "Erreur du service distant"
            ),

            @ApiResponse(
                    responseCode = "503",
                    description = "MS4 indisponible ou circuit ouvert"
            ),

            @ApiResponse(
                    responseCode = "504",
                    description = "Timeout MS4"
            )

    })

    public EvaluationResponse verifier(

            @PathVariable("id") String id

    ) {

        return service.verifier(id);
    }
}