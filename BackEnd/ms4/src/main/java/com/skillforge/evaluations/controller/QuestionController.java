package com.skillforge.evaluations.controller;

import com.skillforge.evaluations.dto.QuestionRequest;
import com.skillforge.evaluations.dto.QuestionResponse;
import com.skillforge.evaluations.service.QuestionService;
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
@RequestMapping("/api/v1/questions")
@Tag(name = "Questions", description = "Gestion des questions d'évaluation")
public class QuestionController {

    private final QuestionService questionService;

    public QuestionController(QuestionService questionService) {
        this.questionService = questionService;
    }

    @GetMapping
    @Operation(summary = "Lister les questions (optionnel : filtrer par évaluation)")
    @ApiResponse(responseCode = "200", description = "Liste des questions")
    public List<QuestionResponse> findAll(
            @Parameter(description = "ID de l'évaluation (optionnel)") @RequestParam(required = false) UUID evaluationId) {
        return questionService.findAll(evaluationId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter une question")
    @ApiResponse(responseCode = "200", description = "Question trouvée")
    @ApiResponse(responseCode = "404", description = "Question non trouvée",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public QuestionResponse findById(@Parameter(description = "ID de la question") @PathVariable UUID id) {
        return questionService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Créer une question")
    @ApiResponse(responseCode = "201", description = "Question créée")
    @ApiResponse(responseCode = "400", description = "Données invalides",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Évaluation non trouvée",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<QuestionResponse> create(@Valid @RequestBody QuestionRequest request) {
        QuestionResponse created = questionService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Modifier une question")
    @ApiResponse(responseCode = "200", description = "Question modifiée")
    @ApiResponse(responseCode = "400", description = "Données invalides",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Question ou évaluation non trouvée",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public QuestionResponse update(@Parameter(description = "ID de la question") @PathVariable UUID id,
                                   @Valid @RequestBody QuestionRequest request) {
        return questionService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer une question (si évaluation BROUILLON)")
    @ApiResponse(responseCode = "204", description = "Question supprimée")
    @ApiResponse(responseCode = "404", description = "Question non trouvée",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Impossible de supprimer une question d'évaluation publiée",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> delete(@Parameter(description = "ID de la question") @PathVariable UUID id) {
        questionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
