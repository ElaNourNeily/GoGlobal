package com.skillforge.evaluations.controller;

import com.skillforge.evaluations.dto.EvaluationRequest;
import com.skillforge.evaluations.dto.EvaluationResponse;
import com.skillforge.evaluations.service.EvaluationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/evaluations")
@Tag(name = "Évaluations", description = "Gestion des évaluations pédagogiques")
public class EvaluationController {

    private final EvaluationService evaluationService;

    public EvaluationController(EvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    @GetMapping
    @Operation(summary = "Lister toutes les évaluations")
    @ApiResponse(responseCode = "200", description = "Liste des évaluations")
    public List<EvaluationResponse> findAll() {
        return evaluationService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une évaluation")
    @ApiResponse(responseCode = "200", description = "Évaluation trouvée")
    @ApiResponse(responseCode = "404", description = "Évaluation non trouvée",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public EvaluationResponse findById(@Parameter(description = "ID de l'évaluation") @PathVariable UUID id) {
        return evaluationService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Créer une évaluation")
    @ApiResponse(responseCode = "201", description = "Évaluation créée")
    @ApiResponse(responseCode = "400", description = "Données invalides",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<EvaluationResponse> create(@Valid @RequestBody EvaluationRequest request) {
        EvaluationResponse created = evaluationService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Modifier une évaluation")
    @ApiResponse(responseCode = "200", description = "Évaluation modifiée")
    @ApiResponse(responseCode = "400", description = "Données invalides",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Évaluation non trouvée",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public EvaluationResponse update(@Parameter(description = "ID de l'évaluation") @PathVariable UUID id,
                                     @Valid @RequestBody EvaluationRequest request) {
        return evaluationService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une évaluation (BROUILLON uniquement)")
    @ApiResponse(responseCode = "204", description = "Évaluation supprimée")
    @ApiResponse(responseCode = "404", description = "Évaluation non trouvée",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Impossible de supprimer une évaluation publiée",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> delete(@Parameter(description = "ID de l'évaluation") @PathVariable UUID id) {
        evaluationService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/publication")
    @Operation(summary = "Publier une évaluation (BROUILLON -> PUBLIEE)")
    @ApiResponse(responseCode = "200", description = "Évaluation publiée")
    @ApiResponse(responseCode = "404", description = "Évaluation non trouvée",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "État incompatible",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public EvaluationResponse publier(@Parameter(description = "ID de l'évaluation") @PathVariable UUID id) {
        return evaluationService.publier(id);
    }

    @GetMapping("/{id}/impact")
    @Operation(summary = "Analyser l'impact des changements sur une évaluation")
    @ApiResponse(responseCode = "200", description = "Analyse de l'impact")
    @ApiResponse(responseCode = "404", description = "Évaluation non trouvée",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public String analyserImpact(@Parameter(description = "ID de l'évaluation") @PathVariable UUID id) {
        return evaluationService.analyserImpact(id);
    }
}
